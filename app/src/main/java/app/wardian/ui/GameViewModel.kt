package app.wardian.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.wardian.BuildConfig
import app.wardian.core.Actions
import app.wardian.core.FocusResult
import app.wardian.core.GameState
import app.wardian.core.Growth
import app.wardian.core.Habit
import app.wardian.core.Placed
import app.wardian.core.Rules
import app.wardian.core.Schedule
import app.wardian.core.ShopItem
import app.wardian.core.Step
import app.wardian.core.Task
import app.wardian.data.StateStore
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
            for (next in saves) withContext(Dispatchers.IO) { store.save(next) }
        }
    }

    /** Every change goes through here so none is left unsaved. */
    private fun update(next: GameState) {
        state = next
        saves.trySend(next)
    }

    /** Seconds left on the 2-minute start, or null when no start is running. */
    var startSecondsLeft by mutableStateOf<Int?>(null)
        private set

    var focusPlanned by mutableIntStateOf(25)
    var focusSecondsLeft by mutableStateOf<Int?>(null)
        private set
    private var focusJob: Job? = null
    private var startJob: Job? = null

    var message by mutableStateOf<String?>(null)

    val nowTask: Task? get() = state.tasks.firstOrNull { !it.isDone }

    fun checkHabit(id: String) {
        val habit = state.habits.firstOrNull { it.id == id } ?: return
        if (today in habit.doneOn) return
        val reward = Rules.habitReward(habit, today)
        update(Actions.checkHabit(state, id, today))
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

    fun startFocus() {
        focusJob?.cancel()
        focusSecondsLeft = focusPlanned * 60
        focusJob = viewModelScope.launch {
            while ((focusSecondsLeft ?: 0) > 0) {
                delay(1000)
                focusSecondsLeft = (focusSecondsLeft ?: 1) - 1
            }
            endFocus(early = false)
        }
    }

    /** Also called when the app goes to the background mid-session. */
    fun endFocus(early: Boolean) {
        val left = focusSecondsLeft ?: return
        focusJob?.cancel()
        val done = (focusPlanned * 60 - left) / 60
        val result = FocusResult(minutesDone = if (early) done else focusPlanned, minutesPlanned = focusPlanned)
        val reward = Rules.focusReward(result)
        update(Actions.finishFocus(state, result, today))
        focusSecondsLeft = null
        message = if (result.finished) "Session held. +$reward dew"
        else "You left after $done min. +$reward dew, and the isopod curled up."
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
