package app.keepwell.ui

import app.keepwell.core.GameState
import app.keepwell.core.Habit
import app.keepwell.core.Kind
import app.keepwell.core.Prop
import app.keepwell.core.Showcase
import app.keepwell.core.Spell
import app.keepwell.core.Suggestion
import app.keepwell.core.Target
import app.keepwell.core.Troop
import app.keepwell.core.Wall
import app.keepwell.core.Week
import java.time.LocalDate
import java.time.LocalTime

/** What one tap on a pile brought in. [n] counts the taps, so the same amount twice still animates twice. */
data class Collect(val got: app.keepwell.core.Stock, val n: Int)

/** The [n]th find the owner cleared while the app ran, and what it gave, so the village bursts it once. */
data class Cleared(val find: app.keepwell.core.Find, val got: app.keepwell.core.Stock, val n: Int)

/**
 * What the screens read and call. [GameViewModel] is the only real one; screenshot tests pass a
 * fake with fixed state and a fixed date, so a golden does not change from one day to the next.
 */
interface GameUi {
    val state: GameState
    val today: LocalDate
    val debug: Boolean
    /** The time of day, for timed habits' windows and the trader. */
    val timeOfDay: LocalTime
    val props: List<Prop>

    // Habits.
    fun checkHabit(id: String)
    /** The last habit kept while the owner looks, so the village turns to its home once. */
    val keptNow: KeptNow? get() = null
    fun newId(): String
    fun saveHabit(habit: Habit)
    fun deleteHabit(id: String)
    /** Puts the habits [ids] names in that order in the Today list. */
    fun sortHabits(ids: List<String>) {}

    // Quit habits ([app.keepwell.core.Quits]).
    /**
     * Adds or edits the quit habit [quit]. A [replacementName] that is not blank is made on the spot
     * as a normal habit, and becomes what the owner does instead when the urge comes.
     */
    fun saveQuit(quit: Habit, replacementName: String?) = saveHabit(quit)
    /** "Not today": the owner confirms the quit habit [id] was kept on their day. Evening only. */
    fun confirmQuit(id: String) {}
    /** "I slipped": the owner's day of the quit habit [id] is not kept. Nothing is taken away. */
    fun slipQuit(id: String) {}
    /** Starts the urge timer of the quit habit [id]. */
    fun startUrge(id: String) {}
    /** Stops the urge timer before its end. It costs nothing. */
    fun stopUrge() {}
    /** Seconds left on the urge timer, or null when none runs. */
    val urgeSecondsLeft: Int? get() = null
    /** The quit habit whose cairn was tapped in the village, by habit id. */
    var selectedCairn: String?
        get() = null
        set(_) {}
    /** Picks up the cairn of the quit habit [habitId] to move it. */
    fun liftCairn(habitId: String) {}

    // A harder version of a habit, after three good weeks.
    val suggestion: Suggestion?
    var growing: String?
    fun acceptGrowth(next: Habit)
    fun declineGrowth()

    // The ember shrine.
    fun brew(spell: Spell)
    /** Takes the last [spell] off the shrine's queue and pays it back. */
    fun unbrew(spell: Spell) {}

    // The weekly chronicle, on the first open of a week.
    val chronicle: Week?
    fun closeChronicle()

    // The What's new card, on the first open after an update ([app.keepwell.core.WhatsNew]).
    val news: app.keepwell.core.Release? get() = null
    fun closeNews() {}

    // The day's rhythm ([app.keepwell.core.Rhythms]).
    /** The evening close while the owner can open it, or null. */
    val evening: app.keepwell.core.Evening? get() = null
    /** The owner read the evening close, so it does not show again this evening. */
    fun closeEvening() {}
    /** Sets the hour the owner's day starts ("My day starts at"). */
    fun setDayStarts(t: LocalTime) {}
    /** Sets the time of the one daily reminder ([app.keepwell.core.DayCall]), or null for none. */
    fun setCall(t: LocalTime?) {}

    // The trader.
    fun buyOffer()

    // Building.
    var placing: Placement?
    val placeFits: Boolean
    var selected: Int?
    var wallDraft: WallDraft?
    var selectedWall: Pair<Int, Int>?
    fun beginWalls()
    fun aimWall(x: Int, z: Int)
    /** Starts a new wall line on tile ([x], [z]), where a finger that draws one went down. */
    fun startWall(x: Int, z: Int) {}
    fun confirmWalls()
    fun upgradeWalls(walls: List<Wall>)
    fun removeWall(x: Int, z: Int)
    fun beginBuild(kind: Kind)
    fun beginMove(id: Int)
    fun aim(tileX: Int, tileZ: Int)
    fun confirmPlace()
    fun upgrade(id: Int)

    // Traps ([app.keepwell.core.Traps]).
    /** The kind of trap being set, while the owner taps tiles to set them. */
    var trapping: app.keepwell.core.TrapKind?
        get() = null
        set(_) {}
    var selectedTrap: Pair<Int, Int>?
        get() = null
        set(_) {}
    fun beginTrap(kind: app.keepwell.core.TrapKind) {}
    fun placeTrap(x: Int, z: Int) {}
    fun rearmTraps() {}
    fun removeTrap(x: Int, z: Int) {}

    // Keepsakes ([app.keepwell.core.Keepsakes]).
    /** The keepsake being placed, while the owner taps a tile to set it down. */
    var placingKeepsake: app.keepwell.core.Keepsake?
        get() = null
        set(_) {}
    /** A tile of the keepsake tapped in the village. */
    var selectedKeepsake: Pair<Int, Int>?
        get() = null
        set(_) {}
    /** Buys an earned keepsake and starts placing it. */
    fun buyKeepsake(e: app.keepwell.core.Earned) {}
    fun beginKeepsake(k: app.keepwell.core.Keepsake) {}
    fun placeKeepsake(x: Int, z: Int) {}
    fun putAwayKeepsake(x: Int, z: Int) {}
    /** Lifts the keepsake on ([x], [z]) and starts placing it again. */
    fun moveKeepsake(x: Int, z: Int) {}
    /** A trap or keepsake held under a finger, or null. */
    val carried: Carried? get() = null
    /** True when [carried] could be set down where it hovers. */
    val carryFits: Boolean get() = false
    /** Picks up the trap on ([x], [z]). */
    fun liftTrap(x: Int, z: Int) {}
    /** Picks up the keepsake on tile ([x], [z]), or the one being placed, centred on that tile. */
    fun liftKeepsake(x: Int, z: Int) {}
    /** Moves what is carried so its corner is over ([x], [z]). */
    fun carryTo(x: Int, z: Int) {}
    /** Sets down what is carried where it hovers, if it fits there. */
    fun dropCarried() {}
    /** The last collect from the piles at the farms and lumber camps, so the village flies its numbers up once. */
    val collected: Collect? get() = null
    /** Collects every pile ([app.keepwell.core.Piles]); the owner tapped a farm, a lumber camp or a pile. */
    fun collect() {}
    /** The last find cleared, so the village bursts it once. */
    val cleared: Cleared? get() = null
    /** Clears the find on tile ([x], [z]) for what it gives ([app.keepwell.core.Wilds]). */
    fun clearFind(x: Int, z: Int) {}
    /** Opens the oldest waiting gift ([app.keepwell.core.GiftRules]) into [present]. */
    fun openGift() {}
    /** What the gift just opened held, until the owner closes it. */
    val present: app.keepwell.core.Present? get() = null
    fun closePresent() {}
    /** The HUD showed a resource's "new" moment ([Hud.fresh]), so it does not play again. */
    fun seeResource(r: app.keepwell.core.Res) {}

    // Army and war.
    val fight: Fight?
    /** Queues [t] at its training building ([app.keepwell.core.Training]). */
    fun train(t: Troop)
    /** Takes the last [t] off its queue and pays it back. */
    fun untrain(t: Troop) {}
    fun research(t: Troop)
    /** Tempers the Keeper's iron gear by one rank ([app.keepwell.core.Keeper.temper]). */
    fun temperKeeper() {}
    fun attack(t: Target)
    fun defend()
    /** The taken place whose outpost raiders try to take back today, or null. */
    val outpostRaid: Target?
    fun defendOutpost()
    fun buildOutpost(id: String)
    fun settleFight()
    fun closeFight()

    // Focus.
    /** The screen lock ([ScreenTimeUi]), or null where there is none, as in most screenshot tests. */
    val screen: ScreenTimeUi? get() = null
    /** The owner's local sky ([SkyUi]), or null where there is none, as in screenshot tests. */
    val sky: SkyUi? get() = null
    var focusPlanned: Int
    val focusSecondsLeft: Int?
    val focusMinutes: Int
    fun startFocus()
    fun leaveFocus()
    /** The session that just ended, while the Focus screen shows its result. */
    val focusOutcome: app.keepwell.core.FocusOutcome? get() = null
    /** The owner closed the result, or left the Focus screen. */
    fun closeFocusOutcome() {}
    /** True while the Focus screen shows. A session that ends then gets a result card; one that ends elsewhere, a toast. */
    var focusOnScreen: Boolean
        get() = false
        set(_) {}

    // The first-run tour.
    /** Starts the village with the habits picked at the welcome ([app.keepwell.core.Onboarding.begin]), and a daily call at [call]. */
    fun begin(picks: List<app.keepwell.core.Starter>, call: LocalTime?) {}
    /** On to the tour's next step: the player tapped Next. */
    fun tourNext()
    /** Ends the tour for good. No control offers it to the player; the tour has no Skip. */
    fun tourEnd()

    // Settings.
    /** Throws the village away for a new one at the tour's first step, as a fresh install has. */
    fun replayTour() {}
    /** Writes the save to [uri], a document the owner made with the system's file picker. */
    fun exportSave(uri: android.net.Uri) {}
    /** Reads a save from [uri] into [pendingImport], where it waits for the owner's yes. */
    fun readImport(uri: android.net.Uri) {}
    /** A save read for import that would replace the village, or null. */
    val pendingImport: GameState? get() = null
    fun confirmImport() {}
    fun cancelImport() {}

    // Debug builds only.
    fun debugSamples()
    fun debugGrant()
    fun debugAddDay()
    fun debugJump(age: Int)
    /** Replaces the village with a hand-laid one for screenshots ([Showcase]). */
    fun debugShowcase(stage: Showcase.Stage)
    /** The time of day and the weather the debug tools force on the village; null fields follow the clock and the sky. */
    var debugSky: ForcedSky
        get() = ForcedSky()
        set(_) {}
}
