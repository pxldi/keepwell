package app.keepwell.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.keepwell.BuildConfig
import app.keepwell.audio.Audio
import app.keepwell.audio.Cues
import app.keepwell.audio.Sfx
import app.keepwell.core.aOrAn
import app.keepwell.core.Actions
import app.keepwell.core.Battle
import app.keepwell.core.Deeds
import app.keepwell.core.BattleResult
import app.keepwell.core.Campaign
import app.keepwell.core.Festivals
import app.keepwell.core.Streaks
import app.keepwell.core.Construction
import app.keepwell.core.Defence
import app.keepwell.core.FocusOutcome
import app.keepwell.core.FocusResult
import app.keepwell.core.GameState
import app.keepwell.core.Gates
import app.keepwell.core.Goal
import app.keepwell.core.Goals
import app.keepwell.core.Chronicle
import app.keepwell.core.Growth
import app.keepwell.core.Offer
import app.keepwell.core.Onboarding
import app.keepwell.core.Tour
import app.keepwell.core.Outposts
import app.keepwell.core.Suggestion
import app.keepwell.core.Week
import app.keepwell.core.Release
import app.keepwell.core.WhatsNew
import app.keepwell.core.Wilds
import app.keepwell.core.Habit
import app.keepwell.core.Hint
import app.keepwell.core.Hints
import app.keepwell.core.Keeper
import app.keepwell.core.Kind
import app.keepwell.core.Spell
import app.keepwell.core.Spells
import app.keepwell.core.Playthrough
import app.keepwell.core.Showcase
import app.keepwell.core.Prop
import app.keepwell.core.Props
import app.keepwell.core.Res
import app.keepwell.core.Routines
import app.keepwell.core.Cairn
import app.keepwell.core.Cairns
import app.keepwell.core.Quits
import app.keepwell.core.Rhythms
import app.keepwell.core.Evening
import app.keepwell.core.Piles
import app.keepwell.core.Rules
import app.keepwell.core.Save
import app.keepwell.core.Schedule
import app.keepwell.core.Stock
import app.keepwell.core.Storage
import app.keepwell.core.Training
import app.keepwell.core.TrapKind
import app.keepwell.core.Keepsake
import app.keepwell.core.Keepsakes
import app.keepwell.core.Earned
import app.keepwell.core.DayCall
import app.keepwell.core.GiftRules
import app.keepwell.core.Present
import app.keepwell.core.Starter
import app.keepwell.core.Trap
import app.keepwell.core.Traps
import app.keepwell.core.Target
import app.keepwell.core.Trader
import app.keepwell.core.Troop
import app.keepwell.core.Village
import app.keepwell.core.Wall
import app.keepwell.core.Walls
import app.keepwell.core.describe
import app.keepwell.data.StateStore
import app.keepwell.focus.Focus
import app.keepwell.remind.KeptInbox
import app.keepwell.screen.ScreenTime
import app.keepwell.screen.ScreenTimeModel
import app.keepwell.sky.SkyModel
import app.keepwell.remind.Reminders
import app.keepwell.widget.TodayWidget
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.Notice
import app.keepwell.ui.kit.NoticeAmount
import app.keepwell.ui.kit.NoticeKind
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A building on its way to a spot: a new one from the build sheet, or one being moved. */
data class Placement(val kind: Kind, val x: Int, val z: Int, val moving: Int? = null)

/**
 * A trap or a keepsake lifted by a long press, its corner over ([x], [z]). [from] is the corner it
 * was lifted from, or null for a put-away keepsake being placed.
 */
data class Carried(
    val x: Int,
    val z: Int,
    val from: Pair<Int, Int>?,
    val trap: Trap? = null,
    val keepsake: Keepsake? = null,
    val cairn: Cairn? = null,
) {
    val size: Int get() = keepsake?.kind?.size ?: if (cairn != null) Cairns.SIZE else 1
}

/** A line of wall being laid: the first tap sets [start], later taps move [end]. */
data class WallDraft(val start: Pair<Int, Int>? = null, val end: Pair<Int, Int>? = null) {
    val tiles: List<Pair<Int, Int>> get() = if (start == null || end == null) emptyList() else Walls.line(start, end)
}

/**
 * A battle on screen. [target] is null for a defence; [outpost] is the place whose outpost is
 * defended.
 */
class Fight(val battle: Battle, val target: Target?, val outpost: Target? = null) {
    var result by mutableStateOf<BattleResult?>(null)
    /** What the battle paid, set when it is settled: the store and the piles together. */
    var paid by mutableStateOf(Stock())
    /** The part of [paid] that waits in a pile to be collected ([app.keepwell.core.Piles]). */
    var piled by mutableStateOf(Stock())
    var held by mutableStateOf(false)
    var stopped by mutableStateOf(false)
    var firstToday by mutableStateOf(false)
    /** The defence ladder's step before and after a daily defence was settled. */
    var ladder by mutableStateOf(0 to 0)
}

/** Habit [habit] was kept just now; [n] tells one keep from the next. */
data class KeptNow(val habit: String, val n: Int)

/** The game for the UI. State loads from [StateStore] once and is saved after every change. */
class GameViewModel(app: Application) : AndroidViewModel(app), GameUi {
    private val store = StateStore(app.filesDir)
    private val saves = Channel<GameState>(Channel.CONFLATED)

    /** Read per use, so a session that runs past midnight counts the new day. */
    override val today: LocalDate get() = LocalDate.now()

    /** False until the save is read. The UI shows nothing and takes no actions before then. */
    var loaded by mutableStateOf(false)
        private set

    override var state by mutableStateOf(GameState())
        private set

    init {
        viewModelScope.launch {
            state = withContext(Dispatchers.IO) { store.load() } ?: firstRun()
            // The ledger starts with the first open, so the first chronicle has a week to look back on.
            if (Chronicle.unstarted(state)) state = Chronicle.close(state, today).also { saves.trySend(it) }
            loaded = true
            // The first open after the update grows the first finds, so they stand before anything is kept.
            Wilds.grow(state, today).let { if (it !== state) update(it) }
            noteFocusWork()
            tick()
            takeKept()
            // Sets every alarm on each launch, which also covers a fresh install or an update.
            withContext(Dispatchers.IO) { Reminders.sync(app, emptyList(), state.habits); Reminders.syncCall(app, state) }
            resumeFocus()
            resumeUrge()
            ScreenTime.publish(app, state, today)
            screen.refresh()
            keepBuilding()
            keepTime()
            for (next in saves) withContext(Dispatchers.IO) { store.save(next) }
        }
    }

    /**
     * Every change goes through here so none is left unsaved. The first change of a day also makes
     * the village yield, and the owner hears what came in.
     */
    private fun update(after: GameState) {
        // Something built on a find clears it, and a kept day grows a new one ([Wilds]).
        val advanced = Hints.closeTour(state, Onboarding.advance(Wilds.grow(Wilds.settle(after), today)), today)
        // A system the owner meets for the first time gets one line, once. A first-time moment is
        // marked when its ring is first drawn ([showMoment]), since a sheet may hide its control now.
        // The What's new card is read first, so no hint lies over it.
        val hint = Hints.due(advanced, today)?.takeIf { !it.ringed && WhatsNew.due(advanced, BuildConfig.VERSION_CODE) == null }
        val hinted = if (hint != null) Hints.shown(advanced, hint, today) else advanced
        // The day's first change notes the village as it began, and a keep or a deed puts the morning line away.
        val at = LocalTime.now()
        val begun = Rhythms.begin(state, hinted, today, at)
        val next = if (Rhythms.acted(state, begun)) Rhythms.greet(begun, today, at) else begun
        // An owner who already uses the lock needs no word about it; the hint still counts as seen.
        if (hint != null && !(hint == Hint.Lock && screen.plan.wanted.on)) hintMessage = hint.text
        // A reorder changes no alarm, so only a habit added, edited or deleted sets them again.
        if (next.habits != state.habits && next.habits.toSet() != state.habits.toSet()) Reminders.sync(app, state.habits, next.habits)
        val newDay = next.activeDays.size > state.activeDays.size
        val yielded = Actions.arrival(state, today)
        val piled = !(next.pile - state.pile).isEmpty
        val before = state
        state = next
        saves.trySend(next)
        // The lock service reads the day's habits from here, so a kept habit banks its minutes at once.
        ScreenTime.publish(app, next, today)
        if (next.habits != before.habits || next.gifts != before.gifts) viewModelScope.launch(Dispatchers.Default) { TodayWidget.draw(app, next) }
        if (newDay && !yielded.isEmpty) {
            dayNotice = Notice(NoticeKind.Reward, "A new day", KwIcon.Day, gains(yielded))
            Audio.playLater(Sfx.Coins, 700)
        }
    }

    /** An action the game turned down: the owner reads why and hears a soft knock. */
    private fun fail(text: String?) {
        if (text != null) notice = Notice(NoticeKind.Blocked, text)
        Audio.play(Sfx.Error)
    }

    /** A plain fact after an action, such as "Wall laid · 6 tiles". */
    private fun say(text: String, icon: KwIcon? = null, amounts: List<NoticeAmount> = emptyList()) {
        notice = Notice(NoticeKind.Info, text, icon, amounts)
    }

    /** Something earned: the amounts lead, the text names where they came from. */
    private fun earn(text: String, amounts: List<NoticeAmount>, icon: KwIcon? = null) {
        notice = Notice(NoticeKind.Reward, text, icon, amounts)
    }

    /**
     * The new day's yield. The app shows it after the notice of the action that began the day, since
     * both are raised in the same moment.
     */
    var dayNotice by mutableStateOf<Notice?>(null)

    /** A one-time explanation of a system met for the first time ([Hints]). */
    var hintMessage by mutableStateOf<String?>(null)

    /** The first-time moment on screen ([MomentLayer]) until OK or until its system is started. */
    var moment by mutableStateOf<Hint?>(null)
        private set

    /** [MomentLayer] drew the ring of moment [h]: it counts as shown, and no other hint comes today. */
    fun showMoment(h: Hint) {
        if (moment == h) return
        moment = h
        update(Hints.shown(state, h, today))
    }

    fun closeMoment() { moment = null }

    /** The next notice to show (kit `NoticeHost`). The app takes it and sets this back to null. */
    var notice by mutableStateOf<Notice?>(null)

    private val app get() = getApplication<Application>()

    // Habits kept from a reminder while the app is open come in at once.
    private val keptListener = KeptInbox.listen(app) { takeKept() }

    /** The screen lock: its settings, permissions and today's minutes in locked apps. */
    override val screen = ScreenTimeModel(app, viewModelScope)

    /** The local sky: its weather is read only while the app is in front ([onAppStart] to [onAppStop]). */
    override val sky = SkyModel(app, viewModelScope)

    override fun onCleared() {
        KeptInbox.stop(app, keptListener)
    }

    /** Takes in the habits kept from a reminder's "Kept" button, each on the day it was pressed. */
    private fun takeKept() {
        if (!loaded) return
        val kept = KeptInbox.drain(app)
        val names = kept.mapNotNull { e -> state.habits.firstOrNull { it.id == e.habitId && e.day !in it.doneOn }?.name }.distinct()
        var s = state
        for (e in kept) s = Actions.checkHabit(s, e.habitId, e.day, e.at, e.millis)
        if (s == state) return
        update(s)
        Reminders.refreshCall(app, state)
        Audio.play(Sfx.HabitKept)
        // The village turns to the last one's home, so a keep from outside is seen as well.
        kept.lastOrNull { e -> state.habits.any { it.id == e.habitId } }?.let { keptNow = KeptNow(it.habitId, (keptNow?.n ?: 0) + 1) }
        say(if (names.size == 1) "${clip(names[0])} kept" else "${names.size} habits kept", KwIcon.Seal)
    }

    // Habits.

    /** The time of day, refreshed every few seconds so windows open and close on screen. */
    override var timeOfDay: LocalTime by mutableStateOf(LocalTime.now())
        private set

    private fun keepTime() {
        viewModelScope.launch {
            while (true) {
                timeOfDay = LocalTime.now()
                delay(15_000)
            }
        }
    }

    /** The outpost raiders try to take back today, or null. */
    override val outpostRaid: Target? get() = Outposts.underAttack(state, today)

    override fun defendOutpost() {
        val t = outpostRaid ?: return
        if (fight != null) return
        tick()
        fight = Fight(Outposts.battle(state, t, seed = System.nanoTime()), null, outpost = t)
        Audio.play(Sfx.RaidersHorn)
    }

    override fun buildOutpost(id: String) {
        val next = Outposts.build(state, id)
        if (next == null) { fail(Campaign.target(id)?.let { Outposts.blocked(state, it) }); return }
        update(next)
    }

    /** The trader's cart and anything else the village shows that is not a building. */
    override val props: List<Prop> get() = Props.of(state, today, timeOfDay)

    override var keptNow by mutableStateOf<KeptNow?>(null)
        private set

    override fun checkHabit(id: String) {
        val habit = state.habits.firstOrNull { it.id == id } ?: return
        if (today in habit.doneOn) return
        val at = LocalTime.now()
        timeOfDay = at
        val w = habit.window
        if (w != null && !w.contains(at)) {
            fail(if (at.isBefore(w.opens)) "Opens at ${clockText(w.opens)}" else "Closed at ${clockText(w.closes)}")
            return
        }
        tick()
        val reward = Rules.harvestShare(state, habit, today)
        val shares = Rules.shares(state, habit, today)
        val before = state
        val keeperBefore = Keeper.level(before)
        update(Actions.checkHabit(state, id, today, at, System.currentTimeMillis()))
        keptNow = KeptNow(id, (keptNow?.n ?: 0) + 1)
        Reminders.dismiss(app, id)
        Reminders.dismissCall(app)
        val grown = state.buildings.firstOrNull { b -> before.buildings.any { it.id == b.id && it.level < b.level } }
        val keeperAfter = Keeper.level(state)
        val keeperUp = keeperAfter > keeperBefore
        val troopsReady = Village.used(state) > Village.used(before)
        val spellsReady = Spells.held(state) > Spells.held(before)
        habitSounds(habit, before)
        if (grown != null) Audio.playLater(Sfx.BuildDone, 900)
        if (troopsReady || spellsReady) Audio.playLater(Sfx.TroopTrained, 850)
        if (keeperUp) Audio.playLater(Sfx.Victory, 1100)
        val name = clip(habit.name)
        // The first keep of a day makes it a kept day, which pays its embers ([Actions.markActive]).
        val dayEmbers = if (today !in before.activeDays) listOf(NoticeAmount(KwIcon.Embers, Rules.DAY_EMBERS, "embers for the day")) else emptyList()
        val cue = habit.routine
        if (cue != null && !Routines.complete(before, cue, today) && Routines.complete(state, cue, today)) {
            Audio.playLater(Cues.star(3), 700)
            val feast = Festivals.today(state, today)?.takeIf { Festivals.today(before, today) == null }
            feast?.let { Audio.playLater(Cues.feast(it), 1300); Audio.playLater(Sfx.Festival, 2100) }
            // The festival gets its own fanfare, so the notice names only the routine.
            earn("${clip(cue)} kept", listOf(deed()) + gains(reward) + dayEmbers + NoticeAmount(KwIcon.Embers, Routines.bonus(state, cue), "embers for the routine"), KwIcon.Seal)
            return
        }
        if (!Rules.isDue(habit, today)) {
            say("$name kept · week met", KwIcon.Seal)
            return
        }
        val timed = if (w != null) listOf(NoticeAmount(KwIcon.Embers, Rules.TIMED_EMBERS, "embers for its window")) else emptyList()
        earn(
            if (grown != null) "${grown.kind.label} level ${grown.level}" else "$name kept",
            listOf(deed()) + gains(reward) + timed + dayEmbers,
            KwIcon.Seal,
        )
    }

    /** The seal on a kept habit, then what it brings in, then anything it set off in the village. */
    private fun habitSounds(habit: Habit, before: GameState) {
        Audio.play(Sfx.HabitKept)
        Audio.play(Sfx.HabitKeptBody)
        if (!Piles.gained(before, state).isEmpty) {
            Audio.playLater(Cues.income(habit.yields), 280)
            if (habit.window != null) Audio.playLater(Sfx.HabitTimed, 520)
        }
        // The Today list flares the habit's flame on the same runs.
        if (state.habits.firstOrNull { it.id == habit.id }?.let { Streaks.milestone(it, today) } != null) Audio.playLater(Sfx.Streak, 700)
        // The bell tower rings for a kept sleep habit as it sets the watch, and the morning bell rings for a routine.
        val watchSet = habit.goal == Goal.Sleep && Goals.building(state, Goal.Sleep) != null
        if (state.bellAt != before.bellAt || watchSet) Audio.playLater(Sfx.BellTower, 900)
        if (state.watch != before.watch) Audio.playLater(Sfx.Wisps, 900)
    }

    /** A harder version of a habit the game suggests today, if any. */
    override val suggestion: Suggestion? get() = Growth.first(state, today)

    /** The habit whose harder version the owner is writing in the editor, after saying yes to one the game could not name. */
    override var growing: String? = null

    override fun acceptGrowth(next: Habit) {
        val id = growing ?: suggestion?.habitId ?: return
        growing = null
        val before = state
        update(Growth.accept(state, id, today, next))
        earn("${clip(next.name)} taken on", listOf(NoticeAmount(KwIcon.Embers, Growth.EMBERS, "embers")), KwIcon.Reward)
    }

    override val chronicle: Week? get() = if (loaded) Chronicle.due(state, today) else null

    // The tour and the week's chronicle come first, so the card never covers them.
    override val news: Release?
        get() = if (loaded && state.tour == Tour.Done && chronicle == null && fight == null) WhatsNew.due(state, BuildConfig.VERSION_CODE) else null

    override fun closeNews() = update(WhatsNew.seen(state, BuildConfig.VERSION_CODE))

    // The day's rhythm. Read with timeOfDay, so the close comes and goes as the clock moves.
    override val evening: Evening? get() = if (loaded) Rhythms.evening(state, today, timeOfDay) else null

    override fun closeEvening() = update(Rhythms.close(state, today, LocalTime.now()))

    override fun setDayStarts(t: LocalTime) = update(Rhythms.setStarts(state, t))

    override fun closeChronicle() {
        update(Chronicle.close(state, today))
    }

    override fun declineGrowth() {
        val id = suggestion?.habitId ?: return
        update(Growth.decline(state, id, today))
        say("Kept as it is", KwIcon.Seal)
    }

    override fun setCall(t: LocalTime?) {
        update(DayCall.set(state, t))
        Reminders.syncCall(app, state)
    }

    // Gifts.

    override var present by mutableStateOf<Present?>(null)
        private set

    override fun openGift() {
        if (present != null) return
        val (next, got) = GiftRules.open(state) ?: return
        present = got
        update(next)
        Audio.play(if (got.friend != null) Sfx.Festival else Sfx.Streak)
        Audio.playLater(Sfx.Coins, 350)
    }

    override fun closePresent() { present = null }

    override fun begin(picks: List<Starter>, call: LocalTime?) {
        if (picks.isEmpty()) return
        update(DayCall.set(Onboarding.begin(state, picks.map { Onboarding.habit(newId(), it) }, today), call))
        Reminders.syncCall(app, state)
        Audio.play(Sfx.BuildDone)
    }

    override fun buyOffer() {
        val at = LocalTime.now()
        Trader.blockedOffer(state, today, at)?.let { fail(it); return }
        tick()
        val offer = Trader.offer(today)
        val before = state
        update(Trader.buyOffer(state, today, at, System.currentTimeMillis()) ?: return)
        say("${offer.label} bought", KwIcon.Trader)
        Audio.play(Sfx.Coins)
        if (offer == Offer.BuildersHour && state.sites.size < before.sites.size) {
            if (Village.hearth(state) > Village.hearth(before)) {
                Audio.playLater(Sfx.HearthRoar, 300)
                Audio.playLater(Sfx.LevelUpBell, 750)
            } else {
                Audio.playLater(Sfx.BuildDone, 300)
            }
        }
    }

    override fun newId(): String = UUID.randomUUID().toString()

    override fun saveHabit(habit: Habit) {
        if (growing == habit.id) { acceptGrowth(habit); return }
        val added = state.habits.none { it.id == habit.id }
        val before = state
        update(Actions.saveHabit(state, habit, today))
        val raised = state.buildings.firstOrNull { b -> before.buildings.none { it.id == b.id } }
        when {
            raised != null -> { say("${raised.kind.label} built", raised.kind.icon); Audio.play(Sfx.BuildDone) }
            added -> say("${clip(habit.name)} added", KwIcon.Seal)
            else -> say("Saved", KwIcon.Edit)
        }
    }

    // Quit habits.

    override var selectedCairn by mutableStateOf<String?>(null)

    override fun saveQuit(quit: Habit, replacementName: String?) {
        val added = state.habits.none { it.id == quit.id }
        val replacement = replacementName?.trim()?.takeIf { it.isNotEmpty() }?.let { Habit(newId(), it) }
        update(Actions.saveQuit(state, quit, replacement, today))
        say(if (added) "${clip(quit.name)} added" else "Saved", if (added) KwIcon.Seal else KwIcon.Edit)
    }

    override fun confirmQuit(id: String) {
        val at = LocalTime.now()
        timeOfDay = at
        Quits.blockedConfirm(state, at)?.let { fail(it); return }
        val habit = state.habits.firstOrNull { it.id == id } ?: return
        val day = Rhythms.day(state, today, at)
        tick()
        val reward = Rules.harvestShare(state, habit, day)
        val before = state
        val next = Quits.confirm(state, id, today, at, System.currentTimeMillis())
        if (next === before) return
        update(next)
        Reminders.dismiss(app, id)
        habitSounds(habit, before)
        val n = Quits.days(state.habits.first { it.id == id })
        // The name stays out of the notice: it is read on the village, where others may look.
        earn("$n ${if (n == 1) "day" else "days"} without", listOf(deed()) + gains(reward), KwIcon.Seal)
    }

    override fun slipQuit(id: String) {
        val next = Quits.slip(state, id, today, LocalTime.now())
        if (next === state) return
        update(next)
        // No notice: the row already shows the days kept, and a slip should pass quietly.
        Audio.play(Sfx.Tab)
    }

    override val urgeSecondsLeft: Int? get() = state.urge?.secondsLeft(now)

    private var urgeJob: Job? = null

    override fun startUrge(id: String) {
        if (!loaded || state.urge != null) return
        update(Quits.startUrge(state, id, System.currentTimeMillis(), today, LocalTime.now()))
        Audio.play(Sfx.FocusStart)
        resumeUrge()
    }

    override fun stopUrge() = settleUrge(stopped = true)

    /** Counts the urge timer down every second while it runs, and settles it at its end. */
    private fun resumeUrge() {
        settleUrge(stopped = false)
        if (state.urge == null || urgeJob?.isActive == true) return
        urgeJob = viewModelScope.launch {
            while (state.urge != null) {
                now = System.currentTimeMillis()
                settleUrge(stopped = false)
                delay(1000 - now % 1000)
            }
        }
    }

    // An urge held to the end shows at the cairn, as a candle and a few sparks, with no notice.
    private fun settleUrge(stopped: Boolean) {
        val next = Quits.settleUrge(state, System.currentTimeMillis(), stopped) ?: return
        val held = next.habits.sumOf { it.urges.held } != state.habits.sumOf { it.urges.held }
        update(next)
        urgeJob?.cancel()
        if (held) Audio.play(Sfx.FocusEnd)
    }

    override fun deleteHabit(id: String) {
        val habit = state.habits.firstOrNull { it.id == id } ?: return
        update(Actions.deleteHabit(state, id))
        say("${clip(habit.name)} deleted")
    }

    override fun sortHabits(ids: List<String>) {
        val next = Actions.sortHabits(state, ids)
        if (next == state) return
        update(next)
        Audio.play(Sfx.Tab)
    }

    // The village.

    override var placing by mutableStateOf<Placement?>(null)

    /** The building whose card is open. */
    private var picked by mutableStateOf<Int?>(null)

    /** The building whose card is open. Tapping one gives its own knock (see [Cues.select]). */
    override var selected: Int?
        get() = picked
        set(id) {
            if (id != null && id != picked) state.buildings.firstOrNull { it.id == id }?.let { Audio.play(Cues.select(it.kind)) }
                ?: state.sites.firstOrNull { it.id == id }?.let { Audio.play(Sfx.BuildWork, 0.4f, 1.2f) }
            picked = id
        }

    /** The wall line being laid, while the owner is laying wall. */
    override var wallDraft by mutableStateOf<WallDraft?>(null)

    /** The wall tile whose card is open. */
    override var selectedWall by mutableStateOf<Pair<Int, Int>?>(null)

    override fun beginWalls() {
        if (state.walls.size >= Walls.max(state)) { fail("All ${Walls.max(state)} wall tiles laid"); return }
        if (!state.store.covers(Walls.LEVELS[0].cost)) { fail(short(Walls.LEVELS[0].cost)); return }
        selected = null
        wallDraft = WallDraft()
    }

    override fun aimWall(x: Int, z: Int) {
        val d = wallDraft ?: return
        Audio.play(Sfx.Tap, 0.35f, 1.6f)
        wallDraft = if (d.start == null) WallDraft(x to z, x to z) else d.copy(end = x to z)
    }

    override fun startWall(x: Int, z: Int) {
        if (wallDraft == null) return
        Audio.play(Sfx.Tap, 0.35f, 1.6f)
        wallDraft = WallDraft(x to z, x to z)
    }

    /** Lays the drafted line and starts the next one where it ended, so a wall can turn corners. */
    override fun confirmWalls() {
        val d = wallDraft ?: return
        Walls.blockedLine(state, d.tiles)?.let { fail(it); return }
        update(Actions.buildWalls(state, d.tiles) ?: return)
        say(if (d.tiles.size == 1) "Wall laid" else "Wall laid · ${d.tiles.size} tiles", KwIcon.Wall)
        Audio.play(Sfx.BuildPlace)
        wallDraft = WallDraft(d.end, d.end)
    }

    override fun upgradeWalls(walls: List<Wall>) {
        Walls.blockedUpgrade(state, walls)?.let { fail(it); return }
        val cost = Walls.upgradeCost(walls)
        if (!state.store.covers(cost)) { fail(short(cost)); return }
        update(Actions.upgradeWalls(state, walls) ?: return)
        say(if (walls.size == 1) "Wall upgraded" else "Wall upgraded · ${walls.size} tiles", wallIcon(walls.first().level + 1))
        Audio.play(Sfx.BuildWork)
    }

    override fun removeWall(x: Int, z: Int) {
        update(Actions.removeWall(state, x, z))
        Audio.play(Sfx.Stone, 0.6f)
        selectedWall = null
    }

    override fun beginBuild(kind: Kind) {
        Village.blockedBuild(state, kind)?.let { fail(it); return }
        val cost = kind.levels[0].cost
        if (!state.store.covers(cost)) { fail(short(cost)); return }
        val spot = Village.freeSpot(state, kind) ?: run { fail("No free spot left"); return }
        placing = Placement(kind, spot.first, spot.second)
    }

    override fun beginMove(id: Int) {
        val b = state.buildings.firstOrNull { it.id == id }
        val c = state.sites.firstOrNull { it.id == id && !it.upgrade }
        selected = null
        placing = when {
            b != null -> Placement(b.kind, b.x, b.z, moving = id)
            c != null -> Placement(c.kind, c.x, c.z, moving = id)
            else -> return
        }
    }

    /** Moves the ghost so its footprint is centred on the tapped tile. */
    override fun aim(tileX: Int, tileZ: Int) {
        val p = placing ?: return
        val off = (p.kind.size - 1) / 2
        val level = Village.hearth(state)
        val x = (tileX - off).coerceIn(Village.openStart(level), Village.openEnd(level) - p.kind.size)
        val z = (tileZ - off).coerceIn(Village.openStart(level), Village.openEnd(level) - p.kind.size)
        if (x != p.x || z != p.z) Audio.play(Sfx.Tap, 0.35f, 1.6f)
        placing = p.copy(x = x, z = z)
    }

    override val placeFits: Boolean get() = placing?.let { Village.fits(state, it.kind.size, it.x, it.z, except = it.moving) } ?: false

    override fun confirmPlace() {
        val p = placing ?: return
        if (p.moving != null) {
            Actions.move(state, p.moving, p.x, p.z)?.let { update(it); placing = null; Audio.play(Sfx.BuildPlace) } ?: run { fail("Something is in the way") }
            return
        }
        tick()
        val next = Actions.build(state, p.kind, p.x, p.z, System.currentTimeMillis())?.let(Onboarding::quick) ?: run { fail("Something is in the way"); return }
        update(next)
        placing = null
        Audio.play(Sfx.BuildPlace)
        if (next.sites.any { it.id == next.nextId - 1 }) {
            Audio.playLater(Sfx.BuildWork, 250)
            say("${p.kind.label} under way", p.kind.icon)
            keepBuilding()
        } else say("${p.kind.label} built", p.kind.icon)
    }

    override var trapping by mutableStateOf<TrapKind?>(null)
    override var selectedTrap by mutableStateOf<Pair<Int, Int>?>(null)

    override fun beginTrap(kind: TrapKind) {
        Traps.blocked(state, kind)?.let { fail(it); return }
        selected = null
        selectedWall = null
        trapping = kind
    }

    override fun placeTrap(x: Int, z: Int) {
        val k = trapping ?: return
        val next = Traps.place(state, k, x, z)
        if (next == null) {
            fail(if (!Traps.fits(state, x, z)) "Something is in the way" else Traps.blocked(state, k))
            return
        }
        update(next)
        Audio.play(Sfx.BuildPlace, 0.7f, 1.3f)
        // Setting stops by itself once no more of this kind can be set.
        if (Traps.blocked(state, k) != null) trapping = null
    }

    override fun rearmTraps() {
        val cost = Traps.rearmCost(state)
        val next = Traps.rearm(state) ?: run { fail(short(cost)); return }
        update(next)
        Audio.play(Sfx.TrapSpike, 0.6f, 0.8f)
        say("Traps set again", KwIcon.Spikepit)
    }

    override fun removeTrap(x: Int, z: Int) {
        update(Traps.remove(state, x, z))
        Audio.play(Sfx.Timber, 0.6f)
        selectedTrap = null
    }

    override var placingKeepsake by mutableStateOf<Keepsake?>(null)
    override var selectedKeepsake by mutableStateOf<Pair<Int, Int>?>(null)

    override fun buyKeepsake(e: Earned) {
        val next = Keepsakes.buy(state, e, today) ?: run { fail(Keepsakes.blocked(state, e, today)); return }
        update(next)
        Audio.play(Sfx.BuildPlace)
        say("${clip(e.label, 30)} is yours", KwIcon.Reward)
        beginKeepsake(next.keepsakes.last())
    }

    override fun beginKeepsake(k: Keepsake) {
        selected = null
        selectedWall = null
        selectedTrap = null
        selectedKeepsake = null
        trapping = null
        placingKeepsake = k
    }

    override fun placeKeepsake(x: Int, z: Int) {
        val k = placingKeepsake ?: return
        val next = Keepsakes.place(state, k, x, z) ?: run { fail("Something is in the way"); return }
        update(next)
        Audio.play(Sfx.BuildPlace, 0.8f, 1.1f)
        placingKeepsake = null
    }

    override fun putAwayKeepsake(x: Int, z: Int) {
        update(Keepsakes.putAway(state, x, z))
        Audio.play(Sfx.Timber, 0.6f)
        selectedKeepsake = null
        say("Put away")
    }

    override fun moveKeepsake(x: Int, z: Int) {
        val k = Keepsakes.at(state, x, z) ?: return
        val i = state.keepsakes.indexOf(k)
        update(Keepsakes.putAway(state, x, z))
        beginKeepsake(state.keepsakes[i])
    }

    override var carried by mutableStateOf<Carried?>(null)
        private set

    override val carryFits: Boolean
        get() = carried?.let { c ->
            when {
                c.trap != null -> Traps.fits(state.copy(traps = state.traps - c.trap), c.x, c.z)
                c.keepsake != null -> Keepsakes.fits(state, c.keepsake, c.x, c.z)
                c.cairn != null -> Cairns.fits(state, c.cairn, c.x, c.z)
                else -> false
            }
        } ?: false

    override fun liftCairn(habitId: String) {
        val c = Cairns.of(state, habitId) ?: return
        selectedCairn = null
        carried = Carried(c.x, c.z, c.x to c.z, cairn = c)
    }

    override fun liftTrap(x: Int, z: Int) {
        val t = Traps.at(state, x, z) ?: return
        selectedTrap = null
        carried = Carried(t.x, t.z, t.x to t.z, trap = t)
    }

    override fun liftKeepsake(x: Int, z: Int) {
        val placing = placingKeepsake
        selectedKeepsake = null
        carried = if (placing != null) {
            val off = (placing.kind.size - 1) / 2
            Carried(fit(x - off, placing.kind.size), fit(z - off, placing.kind.size), null, keepsake = placing)
        } else {
            val k = Keepsakes.at(state, x, z) ?: return
            Carried(k.x!!, k.z!!, k.x to k.z, keepsake = k)
        }
    }

    /** [v] moved so a [size] square starting there stays on the open plot. */
    private fun fit(v: Int, size: Int): Int {
        val level = Village.hearth(state)
        return v.coerceIn(Village.openStart(level), Village.openEnd(level) - size)
    }

    override fun carryTo(x: Int, z: Int) {
        val c = carried ?: return
        val next = c.copy(x = fit(x, c.size), z = fit(z, c.size))
        if (next == c) return
        Audio.play(Sfx.Tap, 0.35f, 1.6f)
        carried = next
    }

    /**
     * Sets the carried trap or keepsake down. A trap that does not fit goes back where it was; a
     * keepsake is put away and waits for a tap, as after Move on its sheet.
     */
    override fun dropCarried() {
        val c = carried ?: return
        carried = null
        val from = c.from
        val k = c.keepsake
        when {
            c.cairn != null -> Cairns.move(state, c.cairn.habit, c.x, c.z)
                ?.let { update(it); Audio.play(Sfx.BuildPlace, 0.7f, 1.2f) }
                ?: fail("Something is in the way. The cairn stays where it was.")
            c.trap != null -> Traps.move(state, c.trap.x, c.trap.z, c.x, c.z)
                ?.let { update(it); Audio.play(Sfx.BuildPlace, 0.7f, 1.3f) }
                ?: fail("Something is in the way. The trap stays where it was.")
            k != null && from == null -> placeKeepsake(c.x, c.z)
            k != null && from != null -> Keepsakes.move(state, from.first, from.second, c.x, c.z)
                ?.let { update(it); Audio.play(Sfx.BuildPlace, 0.8f, 1.1f) }
                ?: run { moveKeepsake(from.first, from.second); fail("Something is in the way. Tap a free tile.") }
        }
    }

    override var collected by mutableStateOf<Collect?>(null)
        private set

    override var cleared by mutableStateOf<Cleared?>(null)

    override fun clearFind(x: Int, z: Int) {
        val find = Wilds.at(state, x, z) ?: return
        val before = state
        update(Wilds.clear(state, x, z) ?: return)
        val got = Piles.gained(before, state)
        cleared = Cleared(find, got, (cleared?.n ?: 0) + 1)
        Audio.play(Sfx.PileCollect)
        got.parts.forEachIndexed { i, (r, _) -> Audio.playLater(Cues.income(r), 120L + i * 160L) }
        if (!Piles.piled(before, state).isEmpty) say("Store full · the rest is in piles")
    }

    override fun collect() {
        if (state.pile.isEmpty) return
        val got = Piles.takes(state)
        if (got.isEmpty) {
            val full = state.pile.parts.map { it.first }.filter { Storage.full(state, it) }
            fail("Store full of ${full.joinToString(" and ") { it.label }}")
            return
        }
        update(Piles.collect(state))
        if (!state.pile.isEmpty) say("Store full · the rest is in piles")
        collected = Collect(got, (collected?.n ?: 0) + 1)
        Audio.play(Sfx.PileCollect)
        got.parts.forEachIndexed { i, (r, _) -> Audio.playLater(Cues.income(r), 160L + i * 160L) }
    }

    override fun upgrade(id: Int) {
        val b = state.buildings.firstOrNull { it.id == id } ?: return
        Village.blockedUpgrade(state, b)?.let { fail(it); return }
        val cost = b.kind.levels[b.level].cost
        if (!state.store.covers(cost)) { fail(short(cost)); return }
        tick()
        val before = state
        update(Actions.upgrade(state, id, System.currentTimeMillis()) ?: return)
        val instant = before.sites.size == state.sites.size &&
            state.buildings.any { it.id == id && it.level > b.level }
        Audio.play(if (instant) Sfx.BuildDone else Sfx.BuildWork)
        say(
            when {
                instant -> "${b.kind.label} level ${b.level + 1}"
                b.kind == Kind.Hall -> "${Village.hearthTitle(b.level + 1)} under way"
                else -> "${b.kind.label} level ${b.level + 1} under way"
            },
            b.kind.icon,
        )
        keepBuilding()
    }

    // Construction.

    private var buildJob: Job? = null

    /** Moves the builders on to now and says what they finished. */
    fun tick() {
        if (!loaded || (state.sites.isEmpty() && !Training.busy(state))) return
        val was = state
        val before = state.sites
        val next = Actions.advance(state, System.currentTimeMillis())
        if (next === state) return
        // Only a finished site or a trained troop is worth a save; progress alone is recomputed from the clock.
        val done = before.filter { c -> next.sites.none { it.id == c.id && it.upgrade == c.upgrade } }
        val trained = next.army != was.army || next.spells != was.spells
        if (done.isEmpty() && !trained) { state = next; return }
        update(next)
        if (done.isEmpty()) {
            val ready = Training.armyReady(state) && !Training.armyReady(was)
            if (ready) {
                Audio.play(Sfx.TroopTrained)
                say("Army ready", KwIcon.Army)
            } else if (!Training.busy(state)) {
                Audio.play(Sfx.TroopTrained)
                if (next.spells != was.spells && next.army == was.army) say("Spells brewed", KwIcon.Shrine) else say("Troops trained", KwIcon.Army)
            }
            return
        }
        val hall = done.firstOrNull { it.kind == Kind.Hall }
        if (hall != null) {
            Audio.play(Sfx.HearthRoar)
            Audio.playLater(Sfx.LevelUpBell, 450)
        } else Audio.play(Sfx.BuildDone)
        // A new Hearth level gets its own fanfare (Celebrations), so it has no notice.
        when {
            hall != null -> {}
            done.size > 1 -> say("${done.size} buildings ready", KwIcon.Builder)
            done[0].upgrade -> say("${done[0].kind.label} level ${done[0].level}", done[0].kind.icon)
            else -> say("${done[0].kind.label} ready", done[0].kind.icon)
        }
    }

    /** Runs [tick] every second while anything is being built. */
    private fun keepBuilding() {
        if (buildJob?.isActive == true || (state.sites.isEmpty() && !Training.busy(state))) return
        buildJob = viewModelScope.launch {
            while (state.sites.isNotEmpty() || Training.busy(state)) {
                delay(1000)
                tick()
            }
        }
    }

    override fun train(t: Troop) {
        tick()
        Actions.blockedTrain(state, t)?.let { fail(it); return }
        update(Actions.train(state, t, System.currentTimeMillis()) ?: return)
        Audio.play(Sfx.TroopTrained)
        Audio.playLater(Cues.troop(t), 120)
        keepBuilding()
    }

    override fun untrain(t: Troop) {
        tick()
        update(Training.cancel(state, t, System.currentTimeMillis()) ?: return)
        Audio.play(Sfx.Tab)
    }

    override fun unbrew(spell: Spell) {
        tick()
        update(Training.cancel(state, spell, System.currentTimeMillis()) ?: return)
        Audio.play(Sfx.Tab)
    }

    override fun seeResource(r: Res) {
        if (r !in state.seen) update(state.copy(seen = state.seen + r))
    }

    override fun brew(spell: Spell) {
        tick()
        Spells.blocked(state, spell)?.let { fail(it); return }
        update(Spells.brew(state, spell, System.currentTimeMillis()) ?: return)
        Audio.play(Sfx.SpellHeal)
        say("${spell.label} brewing · ${shortTime(Training.timeLeft(state, Kind.Shrine))}", spell.icon)
        keepBuilding()
    }

    override fun research(t: Troop) {
        Actions.blockedResearch(state, t)?.let { fail(it); return }
        update(Actions.research(state, t) ?: return)
        Audio.play(Sfx.BuildDone)
        say("${t.plural.replaceFirstChar { it.uppercase() }} level ${Village.troopLevel(state, t)}", t.icon)
    }

    override fun temperKeeper() {
        tick()
        Keeper.blockedTemper(state)?.let { fail(it); return }
        update(Keeper.temper(state) ?: return)
        Audio.play(Sfx.BuildDone)
        say("Keeper's gear rank ${state.keeperGear}", KwIcon.Forge)
    }

    /** "Needs 20 timber". */
    fun short(cost: Stock): String = shortfall(state.store, cost) ?: "Needs more"

    // Battles.

    override var fight by mutableStateOf<Fight?>(null)
        private set

    override fun attack(t: Target) {
        if (fight != null) return
        // The raid it asked for has begun, whatever comes of it.
        moment = null
        tick()
        Gates.blocked(state, t, today)?.let { fail(it); return }
        Deeds.blocked(state)?.let { fail(it); return }
        val ready = Troop.entries.associateWith { Village.ready(state, it) }.filterValues { it > 0 }
        if (ready.isEmpty()) { fail(NobodyInCamp); return }
        fight = Fight(
            Battle(
                t.sites, t.posts, ready, state.troopLevels, seed = System.nanoTime(), field = Campaign.FIELD, toughness = Goals.toughness(state),
                keeper = Keeper.fighting(state), keeperGear = state.keeperGear, spells = state.spells,
            ),
            t,
        )
    }

    override fun defend() {
        if (fight != null) return
        tick()
        Defence.blocked(state)?.let { fail(it); return }
        fight = Fight(Campaign.defence(state, seed = System.nanoTime(), day = today.toEpochDay()), null)
        Audio.play(Sfx.RaidersHorn)
    }

    /** The battle on screen ended. Pays out once. */
    override fun settleFight() {
        val f = fight ?: return
        if (f.result != null) return
        val r = f.battle.result()
        val before = state
        if (f.target != null) {
            f.paid = Campaign.spoils(before, f.target, r)
            update(Actions.settleRaid(before, f.target.id, r))
            f.piled = Piles.piled(before, state)
        } else {
            // A defence called off early has not been held, whatever still stands.
            f.stopped = f.battle.retreated
            f.held = f.battle.holding && !f.stopped
            f.firstToday = before.defendedOn != today
            update(
                when {
                    f.outpost != null -> Outposts.settle(before, today, f.held, standing = Defence.outcome(f.battle).standing)
                    else -> Actions.settleDefence(before, today, f.battle)
                },
            )
            // Food and timber go to the farm and lumber piles, so the store alone shows only part of the pay.
            f.paid = Piles.gained(before, state)
            f.piled = Piles.piled(before, state)
            f.ladder = before.ladder.step to state.ladder.step
        }
        f.result = r
        val won = if (f.target != null) r.stars > 0 else f.held
        if (!f.stopped) Audio.play(if (won) Sfx.Victory else Sfx.Defeat)
    }

    override fun closeFight() {
        fight = null
    }

    // Focus.

    /** The length picked on the Focus screen for the next session. */
    override var focusPlanned by mutableIntStateOf(25)

    /** The wall clock, refreshed every second while a session runs, so the countdown recomposes. */
    private var now by mutableLongStateOf(System.currentTimeMillis())

    /** Seconds left in the running session, or null when none runs. */
    override val focusSecondsLeft: Int? get() = state.focus?.secondsLeft(now)

    /** Minutes of the running session; [focusPlanned] is only the next session's choice. */
    override val focusMinutes: Int get() = state.focus?.minutes ?: focusPlanned

    private var focusJob: Job? = null

    override var focusOutcome by mutableStateOf<FocusOutcome?>(null)
        private set

    override fun closeFocusOutcome() {
        focusOutcome = null
    }

    override var focusOnScreen = false

    // What the running session sped up so far. Sites that finish during it leave the state, so
    // they are noted every second; after a restart only what still runs is known.
    private val focusSites = mutableListOf<Construction>()
    private var focusTrained = false

    private fun noteFocusWork() {
        if (state.focus == null) return
        focusSites += state.sites.filter { c -> focusSites.none { it.id == c.id && it.level == c.level } }
        if (Training.busy(state)) focusTrained = true
    }

    override fun startFocus() {
        if (!loaded || state.focus != null) return
        tick()
        update(Actions.startFocus(state, focusPlanned, System.currentTimeMillis()))
        focusSites.clear()
        focusTrained = false
        focusOutcome = null
        noteFocusWork()
        Audio.play(Sfx.FocusStart)
        resumeFocus()
    }

    /** The "Leave early" button. */
    override fun leaveFocus() = settleFocus(left = true)

    fun onAppStart() {
        sky.start()
        if (!loaded) return
        noteFocusWork()
        tick()
        takeKept()
        resumeFocus()
        resumeUrge()
        keepBuilding()
        ScreenTime.publish(app, state, today)
        screen.refresh()
    }

    /**
     * The activity was stopped. With the screen on that means the owner switched away, which ends
     * the session early. With the screen off the phone was only locked, and the session runs on.
     */
    fun onAppStop(screenOn: Boolean) {
        sky.stop()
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
                noteFocusWork()
                settleFocus(left = false)
                delay(1000 - now % 1000)
            }
        }
    }

    private fun settleFocus(left: Boolean) {
        val session = state.focus ?: return
        val at = System.currentTimeMillis()
        val result = Rules.settleFocus(session, at, left) ?: return
        noteFocusWork()
        // The builders' focus speed counts up to the moment the session ends.
        tick()
        // A session that ended while the phone slept counts for the day it ended on.
        val day = Instant.ofEpochMilli(minOf(at, session.endsAt)).atZone(ZoneId.systemDefault()).toLocalDate()
        if (result.finished) screen.addFocus(day, result.minutesDone)
        update(Actions.finishFocus(state, result, day))
        focusJob?.cancel()
        Focus.stop(app)
        val outcome = Rules.focusOutcome(result, focusSites.toList(), focusTrained)
        focusSites.clear()
        focusTrained = false
        if (result.finished) Audio.play(Sfx.FocusEnd)
        if (focusOnScreen) focusOutcome = outcome
        else if (result.finished) earn("Session held", listOf(deed(), NoticeAmount(KwIcon.Embers, outcome.embers, "embers")), KwIcon.Focus)
        else say("Left early", KwIcon.Focus, listOf(NoticeAmount(KwIcon.Embers, outcome.embers, "embers")))
    }

    // Debug builds only: shortcuts for trying every screen without waiting days.

    override fun debugGrant() {
        val finished = state.sites.size
        val built = Training.finishAll(Actions.finishAll(state, System.currentTimeMillis()))
        // Fills the store to what it holds; a store already over that keeps what it has.
        val cap = Storage.cap(built)
        val full = Res.entries.fold(Stock()) { a, r -> a + Stock.of(r, maxOf(built.store[r], cap[r])) }
        update(built.copy(store = full, deeds = maxOf(built.deeds, Deeds.cap(built))))
        say(if (finished > 0) "Store filled · $finished built" else "Store filled")
    }

    override fun debugAddDay() {
        val first = state.activeDays.minOrNull() ?: today
        update(state.copy(activeDays = state.activeDays + first.minusDays(1)))
        say("${state.activeDays.size} active days", KwIcon.Day)
    }

    override fun debugJump(age: Int) {
        val reached = Actions.finishAll(Playthrough.villageAt(age), System.currentTimeMillis())
        // The scripted player has often just spent its army, so the camps are filled for testing. The
        // troops come free, so the store stays what the player had and within what it holds.
        val now = System.currentTimeMillis()
        val s = Training.finishAll(Playthrough.fill(reached.copy(store = reached.store + Stock(food = 40 * Village.space(reached), timber = 10 * Village.space(reached), iron = 50)), now = now))
            .copy(trainedAt = now, store = reached.store)
        update(s.copy(habits = state.habits, focus = state.focus, activeDays = s.activeDays + state.activeDays, army = s.army))
        say("Jumped to ${Village.hearthTitle(age)}")
    }

    /** Not saved: the village follows the clock again after a restart. */
    override var debugSky by mutableStateOf(ForcedSky())

    /** Throws the village away for a hand-laid one, as it should look in a screenshot. */
    override fun debugShowcase(stage: Showcase.Stage) {
        replaceVillage(Showcase.village(stage, today, System.currentTimeMillis()))
        say("${stage.label.replaceFirstChar { it.uppercase() }} showcase")
    }

    /** Adds three sample habits with some history, so the screens have something to show. */
    override fun debugSamples() {
        val t = today
        fun past(vararg back: Long) = back.map { t.minusDays(it) }.toSet()
        update(
            state.copy(
                habits = state.habits + listOf(
                    Habit("read", "Read", doneOn = past(1, 2, 3, 5), yields = Res.Food),
                    Habit("run", "Run", Schedule.TimesPerWeek(3), doneOn = past(2), yields = Res.Food),
                    Habit("stretch", "Stretch", doneOn = past(1, 3), yields = Res.Timber),
                ).filter { h -> state.habits.none { it.id == h.id } },
                activeDays = state.activeDays + past(1, 2, 3, 5),
            ),
        )
        say("Sample habits added")
    }

    // Settings.

    override fun replayTour() = replaceVillage(firstRun().let { if (Chronicle.unstarted(it)) Chronicle.close(it, today) else it })

    override fun exportSave(uri: Uri) {
        val text = Save.encode(state)
        viewModelScope.launch {
            // "wt" truncates, so a file picked to be overwritten keeps no tail of a longer old save.
            val ok = withContext(Dispatchers.IO) {
                runCatching { app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.encodeToByteArray()) } }.isSuccess
            }
            if (ok) say("Save exported") else fail("Could not write the save there")
        }
    }

    override var pendingImport by mutableStateOf<GameState?>(null)
        private set

    override fun readImport(uri: Uri) {
        viewModelScope.launch {
            val read = withContext(Dispatchers.IO) {
                runCatching { app.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }.mapCatching(Save::decode)
            }
            read.onSuccess { pendingImport = it }.onFailure { e ->
                fail(if (e.message?.contains("newer") == true) "Needs a newer Keepwell" else "Not a Keepwell save")
            }
        }
    }

    override fun confirmImport() {
        val next = pendingImport ?: return
        pendingImport = null
        replaceVillage(next)
        resumeFocus()
        say("Save imported")
    }

    override fun cancelImport() {
        pendingImport = null
    }

    /**
     * Throws the village away for [next]: a new game, an imported save or a showcase. It is set
     * straight, not through update(), whose new-day line belongs to a day played here.
     */
    private fun replaceVillage(new: GameState) {
        // When the owner's day starts belongs to the owner, not the village, so it stays.
        val next = Rhythms.setStarts(new, Rhythms.starts(state))
        focusJob?.cancel()
        Focus.stop(app)
        fight = null
        moment = null
        placing = null
        selected = null
        wallDraft = null
        selectedWall = null
        trapping = null
        selectedTrap = null
        placingKeepsake = null
        selectedKeepsake = null
        carried = null
        Reminders.sync(app, state.habits, next.habits)
        state = next
        saves.trySend(next)
        ScreenTime.publish(app, next, today)
    }

    override val debug: Boolean get() = BuildConfig.DEBUG

    // The first-run tour.

    override fun tourNext() = update(Onboarding.next(state))

    override fun tourEnd() = update(Onboarding.end(state))

    /** Debug builds start the same as a release: the sample habits are a debug-menu entry. */
    // A new village has nothing to compare with, so it starts with this version's card read.
    private fun firstRun(): GameState = WhatsNew.seen(Onboarding.start(), BuildConfig.VERSION_CODE)

    private companion object {

        /** A store or a reward as notice amounts, each resource as its icon. */
        fun gains(stock: Stock): List<NoticeAmount> = stock.parts.map { (r, n) -> NoticeAmount(r.icon, n, r.label) }

        /** The deed a kept habit or a held session brings. */
        fun deed(): NoticeAmount = NoticeAmount(KwIcon.Seal, 1, "deed")

        /** A name the owner typed, short enough for a one-line notice. */
        fun clip(name: String, max: Int = 18): String = name.trim().let { if (it.length > max) it.take(max - 1).trimEnd() + "…" else it }
    }
}

/** Why an attack cannot start: no troops are ready. */
const val NobodyInCamp = "Nobody in camp"
