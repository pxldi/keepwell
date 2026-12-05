package app.keepwell.ui

import app.keepwell.core.GameState
import app.keepwell.core.Habit
import app.keepwell.core.Kind
import app.keepwell.core.Target
import app.keepwell.core.Task
import app.keepwell.core.Troop
import app.keepwell.core.Wall
import java.time.LocalDate

/**
 * What the screens read and call. [GameViewModel] is the only real one; screenshot tests pass a
 * fake with fixed state and a fixed date, so a golden does not change from one day to the next.
 */
interface GameUi {
    val state: GameState
    val today: LocalDate
    val debug: Boolean

    // Habits and tasks.
    val nowTask: Task?
    val startSecondsLeft: Int?
    fun checkHabit(id: String)
    fun startNow()
    fun finishStep()
    fun newId(): String
    fun saveHabit(habit: Habit)
    fun deleteHabit(id: String)
    fun saveTask(task: Task)
    fun deleteTask(id: String)
    fun pinTask(id: String)

    // Building.
    var placing: Placement?
    val placeFits: Boolean
    var selected: Int?
    var wallDraft: WallDraft?
    var selectedWall: Pair<Int, Int>?
    fun beginWalls()
    fun aimWall(x: Int, z: Int)
    fun confirmWalls()
    fun upgradeWalls(walls: List<Wall>)
    fun removeWall(x: Int, z: Int)
    fun beginBuild(kind: Kind)
    fun beginMove(id: Int)
    fun aim(tileX: Int, tileZ: Int)
    fun confirmPlace()
    fun upgrade(id: Int)

    // Army and war.
    val fight: Fight?
    fun train(t: Troop)
    fun research(t: Troop)
    fun attack(t: Target)
    fun defend()
    fun settleFight()
    fun closeFight()

    // Focus.
    var focusPlanned: Int
    val focusSecondsLeft: Int?
    val focusMinutes: Int
    fun startFocus()
    fun leaveFocus()

    // Debug builds only.
    fun debugGrant()
    fun debugAddDay()
    fun debugJump(age: Int)
}
