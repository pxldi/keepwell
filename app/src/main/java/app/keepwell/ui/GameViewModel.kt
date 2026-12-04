package app.keepwell.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.keepwell.BuildConfig
import app.keepwell.core.Actions
import app.keepwell.core.Critter
import app.keepwell.core.FocusResult
import app.keepwell.core.GameState
import app.keepwell.core.Growth
import app.keepwell.core.Habit
import app.keepwell.core.Placed
import app.keepwell.core.Rules
import app.keepwell.core.Schedule
import app.keepwell.core.ShopItem
import app.keepwell.core.Step
import app.keepwell.core.Task
import app.keepwell.data.StateStore
import app.keepwell.focus.Focus
import app.keepwell.remind.Reminders
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

val Catalog = listOf(
    ShopItem("stone", "River stone", 20),
    ShopItem("fern", "Fern", 30),
    ShopItem("log", "Mossy log", 35),
    ShopItem("mushroom", "Coral caps", 45),
    ShopItem("crystal", "Dew crystal", 80, unlockLevel = 2),
)

/** Free spots on the moss, as (x, z) inside the jar. */
// Free slots fill front first (positive z faces the camera), so a new item is not hidden behind
// what is already planted. The first three hold the seed world.
val Slots = listOf(
    -0.2f to 0.12f, 0.22f to 0.1f, 0.04f to -0.22f, -0.04f to 0.27f,
    0.3f to 0.22f, -0.32f to 0.0f, 0.28f to -0.12f, -0.2f to -0.16f,
)

/** The game for the UI. State loads from [StateStore] once and is saved after every change. */
class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = StateStore(app.filesDir)
    private val saves = Channel<GameState>(Channel.CONFLATED)

    /** Read per use, so a session that runs past midnight counts the new day. */
    val today: LocalDate get() = LocalDate.now()

    /** False until the save is read. The UI shows nothing and takes no actions before then. */
    var loaded by mutableStateOf(false)
        private set

    var state by mutableStateOf(GameState())
        private set

    /** The glass is fogged until the owner does something today; a restart does not re-fog it. */
    val fogged: Boolean get() = loaded && today !in state.activeDays

    init {
        viewModelScope.launch {
            state = withContext(Dispatchers.IO) { store.load() } ?: firstRun(today)
            loaded = true
            // Sets every alarm on each launch, which also covers a fresh install or an update.
            withContext(Dispatchers.IO) { Reminders.sync(app, emptyList(), state.habits) }
            resumeFocus()
            for (next in saves) withContext(Dispatchers.IO) { store.save(next) }
        }
    }

    /** Every change goes through here so none is left unsaved. */
    private fun update(next: GameState) {
        if (next.habits != state.habits) Reminders.sync(app, state.habits, next.habits)
        state = next
        saves.trySend(next)
    }

    /** Seconds left on the 2-minute start, or null when no start is running. */
    var startSecondsLeft by mutableStateOf<Int?>(null)
        private set

    /** The length picked on the Focus screen for the next session. */
    var focusPlanned by mutableIntStateOf(25)

    /** The wall clock, refreshed every second while a session runs, so the countdown recomposes. */
    private var now by mutableLongStateOf(System.currentTimeMillis())

    /** Seconds left in the running session, or null when none runs. */
    val focusSecondsLeft: Int? get() = state.focus?.secondsLeft(now)

    /** Minutes of the running session; [focusPlanned] is only the next session's choice. */
    val focusMinutes: Int get() = state.focus?.minutes ?: focusPlanned

    private var focusJob: Job? = null
    private val app get() = getApplication<Application>()
    private var startJob: Job? = null

    var message by mutableStateOf<String?>(null)

    val nowTask: Task? get() = state.tasks.firstOrNull { !it.isDone }

    fun checkHabit(id: String) {
        val habit = state.habits.firstOrNull { it.id == id } ?: return
        if (today in habit.doneOn) return
        val reward = Rules.habitReward(habit, today)
        update(Actions.checkHabit(state, id, today))
        Reminders.dismiss(app, id)
        message = "${habit.name}: +$reward dew"
    }

    /** Wiping the glass and pressing the start pill both land here. */
    fun startNow() {
        if (startSecondsLeft != null) return
        update(Actions.startTask(state, today))
        startSecondsLeft = 120
        startJob = viewModelScope.launch {
            while ((startSecondsLeft ?: 0) > 0) {
                delay(1000)
                startSecondsLeft = (startSecondsLeft ?: 1) - 1
            }
        }
        message = "Started. +${Rules.START_BONUS} dew for starting"
    }

    fun finishStep() {
        val task = nowTask ?: return
        val step = task.nextStep?.text ?: return
        update(Actions.completeStep(state, task.id, today))
        startJob?.cancel()
        startSecondsLeft = null
        message = "“$step” done: +${Rules.STEP_REWARD} dew"
    }

    /** A bought item waiting to be rubbed clean before it goes into the jar. */
    var pending by mutableStateOf<ShopItem?>(null)
        private set

    fun buy(item: ShopItem): Boolean {
        val used = state.world.map { it.x to it.y }.toSet()
        val slot = Slots.firstOrNull { it !in used } ?: run { message = "The jar is full"; return false }
        val next = Actions.buy(state, item, slot.first, slot.second)
        if (next == null) {
            message = if (Rules.level(state.xp) < item.unlockLevel) "${item.name} unlocks at level ${item.unlockLevel}"
            else "${item.price - state.balance} more dew for ${item.name}"
            return false
        }
        pendingState = next
        pending = item
        return true
    }

    private var pendingState: GameState? = null

    fun plant() {
        val item = pending ?: return
        pendingState?.let { update(it) }
        pendingState = null
        pending = null
        message = "${item.name} planted. It grows on the days you show up."
    }

    /** What the open cocoon holds, drawn when it opens. Null while no cocoon is open. */
    var hatching by mutableStateOf<Critter?>(null)
        private set

    /** True when the open cocoon holds a species the owner does not keep yet. */
    var hatchingFirst by mutableStateOf(false)
        private set

    // Closing before the split and opening again draws anew. Nothing is spent until the split,
    // so a second draw costs the owner nothing and gains them little.
    fun openCocoon() {
        if (hatching != null || Rules.cocoonsWaiting(state) == 0) return
        val c = Rules.hatch(state.critters, Random.nextDouble())
        hatchingFirst = state.critters.none { it.species == c.species }
        hatching = c
    }

    /** The cocoon split: the companion is kept now, before the owner taps through. */
    fun splitCocoon() {
        hatching?.let { update(Actions.hatch(state, it)) }
    }

    fun letIn() {
        val c = hatching ?: return
        hatching = null
        message = "${Rules.describe(c)} moved into the jar."
    }

    fun closeCocoon() {
        hatching = null
    }

    fun startFocus() {
        if (!loaded || state.focus != null) return
        update(Actions.startFocus(state, focusPlanned, System.currentTimeMillis()))
        resumeFocus()
    }

    /** The "Leave early" button. */
    fun leaveFocus() = settleFocus(left = true)

    /**
     * The activity was started: pay out a session that ended while the app was away. A session
     * still running gets its ticker and notification back after the process was killed.
     */
    fun onAppStart() {
        if (loaded) resumeFocus()
    }

    /**
     * The activity was stopped. With the screen on that means the owner switched away, which ends
     * the session early. With the screen off the phone was only locked, and the session runs on.
     */
    fun onAppStop(screenOn: Boolean) {
        if (loaded && screenOn) settleFocus(left = true)
    }

    private fun resumeFocus() {
        settleFocus(left = false)
        val session = state.focus ?: return
        Focus.start(app, session)
        if (focusJob?.isActive == true) return
        focusJob = viewModelScope.launch {
            while (state.focus != null) {
                now = System.currentTimeMillis()
                settleFocus(left = false)
                delay(1000 - now % 1000)
            }
        }
    }

    private fun settleFocus(left: Boolean) {
        val session = state.focus ?: return
        val at = System.currentTimeMillis()
        val result = Rules.settleFocus(session, at, left) ?: return
        // A session that ended while the phone slept counts for the day it ended on.
        val day = Instant.ofEpochMilli(minOf(at, session.endsAt)).atZone(ZoneId.systemDefault()).toLocalDate()
        update(Actions.finishFocus(state, result, day))
        focusJob?.cancel()
        Focus.stop(app)
        val reward = Rules.focusReward(result)
        message = if (result.finished) "Session held. +$reward dew"
        else "You left after ${result.minutesDone} min. +$reward dew, and ${curledUp()}."
    }

    private fun curledUp(): String {
        val kinds = state.critters.mapNotNull { Rules.species(it.species) }
        return if (kinds.size == 1) "the ${kinds.single().name} curled up" else "your companions curled up"
    }

    fun newId(): String = UUID.randomUUID().toString()

    fun saveHabit(habit: Habit) {
        val added = state.habits.none { it.id == habit.id }
        update(Actions.saveHabit(state, habit))
        message = if (added) "${habit.name.trim()} added. Long-press a stake to change it." else "Saved"
    }

    fun deleteHabit(id: String) {
        val habit = state.habits.firstOrNull { it.id == id } ?: return
        update(Actions.deleteHabit(state, id))
        message = "${habit.name} deleted. The dew it earned stays."
    }

    fun saveTask(task: Task) {
        val added = state.tasks.none { it.id == task.id }
        val next = Actions.saveTask(state, task)
        if (next == state) return
        // An edit can change the step a running start is on, so that start ends here.
        if (task.id == nowTask?.id) stopStart()
        update(next)
        message = if (added) "${task.name.trim()} added. Long-press a stake to change it." else "Saved"
    }

    fun deleteTask(id: String) {
        val task = state.tasks.firstOrNull { it.id == id } ?: return
        if (id == nowTask?.id) stopStart()
        update(Actions.deleteTask(state, id))
        message = "${task.name} deleted"
    }

    fun pinTask(id: String) {
        if (startSecondsLeft != null) { message = "Finish the running step first"; return }
        update(Actions.pinTask(state, id))
    }

    private fun stopStart() {
        startJob?.cancel()
        startSecondsLeft = null
    }

    private companion object {
        /**
         * A real install starts with an empty jar and one fern sprout. Debug builds get a demo
         * world with a week of history, for screenshots and for trying the flows.
         */
        fun firstRun(today: LocalDate): GameState =
            if (BuildConfig.DEBUG) demo(today)
            else GameState(world = listOf(Placed("fern", Slots[0].first, Slots[0].second, Growth.Sprout, 0)))

        fun demo(today: LocalDate): GameState {
            fun past(vararg back: Long) = back.map { today.minusDays(it) }.toSet()
            return GameState(
                balance = 128,
                xp = 140,
                habits = listOf(
                    Habit("read", "Read", smallestVersion = "1 page", doneOn = past(1, 2, 3, 5, 6, 7)),
                    Habit("run", "Run", Schedule.TimesPerWeek(3), doneOn = past(2, 5)),
                    Habit("stretch", "Stretch", smallestVersion = "1 minute", doneOn = past(1, 3, 4)),
                ),
                tasks = listOf(
                    Task(
                        "tax", "Tax letter",
                        listOf(Step("Open the envelope"), Step("Find last year's form"), Step("Fill in page 1"), Step("Post it")),
                    ),
                ),
                world = listOf(
                    Placed("fern", Slots[0].first, Slots[0].second, Growth.Grown, 8),
                    Placed("mushroom", Slots[1].first, Slots[1].second, Growth.Sprout, 3),
                    Placed("stone", Slots[2].first, Slots[2].second, Growth.Grown, 9),
                ),
                activeDays = past(1, 2, 3, 4, 5, 6, 7),
            )
        }
    }
}
