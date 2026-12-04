package app.wardian.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

/** In-memory demo state. Room replaces this in the alpha (PLAN.md, roadmap step 2). */
class GameViewModel : ViewModel() {
    val today: LocalDate = LocalDate.now()

    var state by mutableStateOf(seed(today))
        private set

    /** The glass is fogged until the owner starts something today. */
    var fogged by mutableStateOf(true)
        private set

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
        state = Actions.checkHabit(state, id, today)
        clearFog()
        message = "${habit.name}: +$reward dew"
    }

    /** Wiping the glass and pressing the start pill both land here. */
    fun startNow() {
        if (startSecondsLeft != null) return
        state = Actions.startTask(state, today)
        clearFog()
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
        state = Actions.completeStep(state, task.id, today)
        startJob?.cancel()
        startSecondsLeft = null
        message = "“$step” done: +${Rules.STEP_REWARD} dew"
    }

    private fun clearFog() {
        fogged = false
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
        pendingState?.let { state = it }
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
        state = Actions.finishFocus(state, result, today)
        focusSecondsLeft = null
        clearFog()
        message = if (result.finished) "Session held. +$reward dew"
        else "You left after $done min. +$reward dew, and the isopod curled up."
    }

    private companion object {
        fun seed(today: LocalDate): GameState {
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
