@file:UseSerializers(DaySerializer::class, TimeSerializer::class)

package app.keepwell.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/** How often a habit is due. The serial names are part of the save format: never rename them. */
@Serializable
sealed interface Schedule {
    @Serializable
    @SerialName("daily")
    data object Daily : Schedule

    @Serializable
    @SerialName("per-week")
    data class TimesPerWeek(val times: Int) : Schedule
}

/**
 * A habit's target time and the window round it, for example 7:00 with 6:45 to 7:15. The habit can
 * be kept only inside the window. A window never crosses midnight: [fitted] trims it to the day.
 */
@Serializable
data class Window(val at: LocalTime, val early: Int = 15, val late: Int = 15) {
    val opens: LocalTime get() = at.minusMinutes(early.toLong())
    val closes: LocalTime get() = at.plusMinutes(late.toLong())

    fun contains(t: LocalTime): Boolean = !t.isBefore(opens) && !t.isAfter(closes)

    /** This window with its edges pulled in so it starts and ends on the same day. */
    fun fitted(): Window {
        val minute = at.hour * 60 + at.minute
        return copy(at = at.withSecond(0).withNano(0), early = early.coerceIn(0, minute), late = late.coerceIn(0, 24 * 60 - 1 - minute))
    }
}

/**
 * What a habit asks: [Do] is a habit kept by doing it; [Quit] is a habit kept by not doing something
 * ([Quits]). The names are save ids.
 */
@Serializable
enum class HabitKind { Do, Quit }

@Serializable
data class Habit(
    val id: String,
    val name: String,
    val schedule: Schedule = Schedule.Daily,
    /**
     * No longer used: a day counts only when the habit itself is done. Kept so saves that have it
     * still load; its value is ignored and dropped the next time the habit is saved. A day ticked
     * with the old smallest version is in [doneOn] like any other and stays kept.
     */
    val smallestVersion: String? = null,
    val doneOn: Set<LocalDate> = emptySet(),
    /** The time of day to be reminded, or null for no reminder. */
    val remindAt: LocalTime? = null,
    /**
     * No longer read by the rules: since storage caps every kept habit brings its share of every
     * resource ([Rules.harvestShare]). Kept so saves load; it still picks the habit's medal and sound.
     */
    val yields: Res = Res.Food,
    /** The time it is kept at, or null for any time of day. */
    val window: Window? = null,
    /** What it works towards; a goal gives the village a building of its own. */
    val goal: Goal? = null,
    /** How many times the owner took a harder version ([Growth]). */
    val grown: Int = 0,
    /** The last day the owner answered a harder-version suggestion, yes or no. */
    val askedOn: LocalDate? = null,
    /** The cue of the routine it belongs to ([Routines]), or null when it stands alone. */
    val routine: String? = null,
    /**
     * The day it was made, so its history starts there. Habits from before this field take their
     * first kept day ([Save.decode]); one never kept has none and shows its whole history.
     */
    val since: LocalDate? = null,
    /** A normal habit, or one the owner is quitting. It is set when the habit is made and never changes. */
    val kind: HabitKind = HabitKind.Do,
    /** For a quit habit: the id of the normal habit kept instead when the urge comes ([Quits.replacement]). */
    val replacement: String? = null,
    /** For a quit habit: the days the owner said they slipped. Such a day is not kept; nothing else changes. */
    val slipped: Set<LocalDate> = emptySet(),
    /** For a quit habit: the urges held to the end on the last day one was. */
    val urges: Urges = Urges(),
    /** The picture the owner picked for it, or null for the one its name suggests ([HabitIcon.of]). */
    val icon: HabitIcon? = null,
) {
    val quit: Boolean get() = kind == HabitKind.Quit
}

data class FocusResult(val minutesDone: Int, val minutesPlanned: Int) {
    val finished: Boolean get() = minutesDone >= minutesPlanned
}

/**
 * What a settled focus session did, for its result card: the [embers] it paid, the [sites] the
 * builders worked on at focus speed, whether a training queue ran faster, and the minutes of
 * screen time it [banked] for the lock.
 */
data class FocusOutcome(
    val result: FocusResult,
    val embers: Int,
    val sites: List<Construction>,
    val trained: Boolean,
    val banked: Int,
) {
    val sped: Boolean get() = sites.isNotEmpty() || trained
}

/**
 * A running focus session. Times are epoch milliseconds and the session is saved, so it keeps
 * counting while the phone sleeps or the app is killed, and pays out when the app next runs.
 */
@Serializable
data class FocusSession(val minutes: Int, val startedAt: Long) {
    val endsAt: Long get() = startedAt + minutes * 60_000L

    fun secondsLeft(now: Long): Int = ((endsAt - now + 999) / 1000).coerceAtLeast(0).toInt()
}

@Serializable
data class GameState(
    val habits: List<Habit> = emptyList(),
    val activeDays: Set<LocalDate> = emptySet(),
    val focus: FocusSession? = null,
    val store: Stock = Stock(),
    /** Food and timber gathered at the farms and lumber camps and not collected yet ([Piles]). */
    val pile: Stock = Stock(),
    val buildings: List<Building> = emptyList(),
    /** Trained troops in the camps. Troops sent into an attack are spent and leave this count. */
    val army: Map<Troop, Int> = emptyMap(),
    val troopLevels: Map<Troop, Int> = emptyMap(),
    /** Campaign targets that are yours. */
    val taken: Set<String> = emptySet(),
    /** Places of [taken] built up into outposts, which pay their tribute twice. */
    val outposts: Set<String> = emptySet(),
    /** The last time raiders came for an outpost, and whether they were driven off. */
    val retake: Retake = Retake(),
    /** Best stars per target. */
    val stars: Map<String, Int> = emptyMap(),
    /** What the trader sold on the last day anyone traded. */
    val trade: Trade = Trade(),
    /** Days kept per goal, which level its building. It outlives the goal's habits. */
    val goals: Map<Goal, GoalDays> = emptyMap(),
    /** When the morning bell of a kept routine last rang, in epoch milliseconds. Builders work faster for an hour after. */
    val bellAt: Long? = null,
    /** The night watch of the last kept bedtime habit, and its free wisp for the next defence. */
    val watch: Watch = Watch(),
    /** The last day a defence was held; it pays once a day. */
    val defendedOn: LocalDate? = null,
    val banners: Int = 0,
    /** The defence ladder: held defences in a row make the next raiders stronger and better paid ([Defence]). */
    val ladder: Ladder = Ladder(),
    val nextId: Int = 1,
    /** Buildings and upgrades under way. */
    val sites: List<Construction> = emptyList(),
    /** When [sites] last moved on, in epoch milliseconds. */
    val clock: Long = 0,
    /** Wall tiles round the village. */
    val walls: List<Wall> = emptyList(),
    /** The first-run tour's step ([Onboarding]). Saves from before the tour have none and never show it. */
    val tour: Tour = Tour.Done,
    /** The village when the last weekly chronicle closed ([Chronicle]). */
    val ledger: Ledger = Ledger(),
    /** Steady days, which level the Keeper ([Keeper]). */
    val steady: Steady = Steady(),
    /** Iron gear rank forged for the Keeper ([Keeper]). */
    val keeperGear: Int = 0,
    /** Spells brewed at the ember shrine and not used yet ([Spells]). */
    val spells: Map<Spell, Int> = emptyMap(),
    /** The village event of the last day a whole routine was kept ([Festivals]). */
    val festival: Festival? = null,
    /** This week's blight camps already broken ([Incursions]). */
    val blight: Blight = Blight(),
    /** Traps round the village ([Traps]). */
    val traps: List<Trap> = emptyList(),
    /** One-time explanations already shown ([Hints]). */
    val hints: Set<Hint> = emptySet(),
    /** The last day a hint was shown, or the tour ended; one hint a day at most ([Hints.due]). */
    val hintedOn: LocalDate? = null,
    /**
     * Resources whose "new" moment has played in the HUD. A new village starts with none. Files
     * from before this field count all four as seen ([Save.decode]), since their owner knows them.
     */
    val seen: Set<Res> = emptySet(),
    /** Troops and spells waiting to be trained, per training building ([Training]). */
    val queues: Map<Kind, Queue> = emptyMap(),
    /** When [queues] last moved on, in epoch milliseconds. */
    val trainedAt: Long = 0,
    /** Keepsakes bought, placed or put away ([Keepsakes]). */
    val keepsakes: List<Keepsake> = emptyList(),
    /** Focus sessions held to the end. Files from before this field start at 0. */
    val focusHeld: Int = 0,
    /** What the village can still start ([Deeds]). Files from before this field start with [Deeds.START]. */
    val deeds: Int = Deeds.START,
    /** When the owner's day starts, and the morning line and evening close already seen ([Rhythms]). */
    val rhythm: Rhythm = Rhythm(),
    /** The urge timer of a quit habit while it runs ([Quits.startUrge]). */
    val urge: Urge? = null,
    /** Where each quit habit's cairn stands in the village ([Cairns]). */
    val cairns: List<Cairn> = emptyList(),
    /** The versionCode whose What's new card the owner has read ([WhatsNew]). Files from before it start at 0. */
    val newsSeen: Int = 0,
    /** Wild things grown into the village from the forest, waiting to be cleared ([Wilds]). */
    val finds: Finds = Finds(),
    /** The gifts of full days, and with them the animals that live here ([GiftRules]). */
    val gifts: Gifts = Gifts(),
)

/**
 * The habit and focus rules. Every function is pure so the numbers can be tuned and tested
 * without a device. Principle from PRODUCT.md: nothing earned is ever taken away.
 */
object Rules {
    const val MOMENTUM_CAP = 10

    /** A habit's share of the harvest grows this many percent per point of momentum. */
    const val MOMENTUM_PERCENT = 2

    /** Coming back after a miss adds this many percent to a habit's share. */
    const val COMEBACK_PERCENT = 10
    const val FOCUS_FINISH_BONUS_PERCENT = 20
    /** Embers for keeping a timed habit inside its window, on top of its own resource. */
    const val TIMED_EMBERS = 9

    /**
     * Embers for each kept day. The Hearth's levels wait for kept days and cost embers, so a player
     * with only untimed habits has the 25 embers for Kindling on the sixth kept day, when its gate opens.
     */
    const val DAY_EMBERS = 3

    /** The days momentum looks back on. */
    const val LOOKBACK = 14

    /** Days [habit] asks for in [LOOKBACK] days: every day, or its weekly count twice. */
    fun asked(habit: Habit): Int = when (val s = habit.schedule) {
        Schedule.Daily -> LOOKBACK
        is Schedule.TimesPerWeek -> (s.times * LOOKBACK / 7).coerceAtLeast(1)
    }

    /** Days kept in the [LOOKBACK] days before [day]. */
    fun keptBefore(habit: Habit, day: LocalDate): Int = (1..LOOKBACK).count { habit.doneOn.contains(day.minusDays(it.toLong())) }

    /**
     * Momentum measures a habit against what it asks: the share of its asked days kept in the last
     * [LOOKBACK], scaled to [LOOKBACK] and capped at [MOMENTUM_CAP]. A daily habit's momentum is its
     * days kept, as before; a 3-a-week habit kept on all 6 of its days reaches the cap too, so a
     * weekly schedule is never paid less for being weekly. A miss dents it; it never drops to zero at once.
     */
    fun momentum(habit: Habit, day: LocalDate): Int {
        val a = asked(habit)
        val k = keptBefore(habit, day).coerceAtMost(a)
        return ((k * LOOKBACK + a / 2) / a).coerceAtMost(MOMENTUM_CAP)
    }

    /**
     * True when keeping [habit] on [day] comes back after a miss: a daily habit missed yesterday, or
     * the first keep of the week for a weekly habit that fell short of its count last week.
     */
    fun comeback(habit: Habit, day: LocalDate): Boolean {
        if (habit.doneOn.isEmpty()) return false
        return when (val s = habit.schedule) {
            Schedule.Daily -> !habit.doneOn.contains(day.minusDays(1))
            is Schedule.TimesPerWeek -> {
                val monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val last = monday.minusDays(7)
                habit.doneOn.any { it.isBefore(monday) } &&
                    habit.doneOn.none { !it.isBefore(monday) && it.isBefore(day) } &&
                    habit.doneOn.count { !it.isBefore(last) && it.isBefore(monday) } < s.times
            }
        }
    }

    fun isDue(habit: Habit, day: LocalDate): Boolean = when (val s = habit.schedule) {
        Schedule.Daily -> true
        is Schedule.TimesPerWeek -> {
            val monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            habit.doneOn.count { !it.isBefore(monday) && !it.isAfter(day) } < s.times
        }
    }

    /**
     * A reminder only speaks for a habit still due that day, so a kept habit stays quiet. A timed
     * habit whose window has closed by [at] stays quiet too: it can no longer be kept today.
     */
    fun shouldRemind(habit: Habit, day: LocalDate, at: LocalTime? = null): Boolean =
        habit.remindAt != null && day !in habit.doneOn && day !in habit.slipped && isDue(habit, day) &&
            (at == null || habit.window == null || !at.isAfter(habit.window.closes))

    /**
     * True when [habit] can be ticked at [at]. A habit without a window can be ticked at any time; a
     * timed one only inside its window, so a call without a time cannot tick it.
     */
    fun canCheck(habit: Habit, at: LocalTime?): Boolean = habit.window == null || (at != null && habit.window.contains(at))

    /** The first moment after [now] that shows [at] on the clock; on a day that skips it, the system's shifted time. */
    fun nextReminder(at: LocalTime, now: ZonedDateTime): ZonedDateTime {
        val today = ZonedDateTime.of(now.toLocalDate(), at, now.zone)
        return if (today.isAfter(now)) today else ZonedDateTime.of(now.toLocalDate().plusDays(1), at, now.zone)
    }

    /** How many percent a habit's share of the harvest grows: momentum, and coming back after a miss. */
    fun bonusPercent(habit: Habit, day: LocalDate): Int =
        momentum(habit, day) * MOMENTUM_PERCENT + if (comeback(habit, day)) COMEBACK_PERCENT else 0

    /** The habits [day]'s count is out of: those still due, and those already kept on it. */
    fun forToday(habits: List<Habit>, day: LocalDate): List<Habit> = habits.filter { day in it.doneOn || isDue(it, day) }

    /**
     * How many habits [day]'s harvest is shared among: those due or kept that day, [habit] counted
     * even when it is no longer in the list, as after the keep step's undo.
     */
    fun shares(s: GameState, habit: Habit, day: LocalDate): Int =
        Rules.forToday(s.habits.filter { it.id != habit.id } + habit, day).size.coerceAtLeast(1)

    /**
     * What keeping [habit] on [day] brings in: its share of the day's harvest ([Village.harvest]),
     * one part for each habit due that day, grown by [bonusPercent]. Keeping every habit brings in
     * the whole harvest. Each resource rounds up, so no habit ever brings nothing. Once a weekly
     * habit's count is met it brings nothing; ticking it still counts for the record and its goal.
     */
    fun harvestShare(s: GameState, habit: Habit, day: LocalDate): Stock {
        if (!isDue(habit, day)) return Stock()
        val n = shares(s, habit, day)
        val pct = 100 + bonusPercent(habit, day)
        val h = Village.harvest(s)
        return Res.entries.fold(Stock()) { a, r -> a + Stock.of(r, ((h[r].toLong() * pct + 100L * n - 1) / (100L * n)).toInt()) }
    }

    /** Everything keeping [habit] on [day] pays: its share of the harvest, and embers when it is timed and in its window. */
    fun pays(s: GameState, habit: Habit, day: LocalDate): Stock {
        val share = harvestShare(s, habit, day)
        return if (habit.window != null && isDue(habit, day)) share + Stock(embers = TIMED_EMBERS) else share
    }

    /** Embers from a session. Leaving early keeps half the minutes done; nothing is confiscated. */
    fun focusReward(r: FocusResult): Int {
        val minutes = r.minutesDone.coerceAtMost(r.minutesPlanned)
        return if (r.finished) minutes + minutes * FOCUS_FINISH_BONUS_PERCENT / 100 else minutes / 2
    }

    /**
     * The result card for [result]. Only a session held to the end banks screen time, half its
     * minutes as [ScreenLock.bank] counts them.
     */
    fun focusOutcome(result: FocusResult, sites: List<Construction>, trained: Boolean) = FocusOutcome(
        result, focusReward(result), sites.distinctBy { it.id to it.level }, trained,
        if (result.finished) ScreenLock.bank(0, 0, result.minutesDone) else 0,
    )

    /**
     * What [f] has earned at [now]: null while it still runs. A session past its end counts as
     * held even if the owner left after the end; [left] before the end pays the minutes done.
     */
    fun settleFocus(f: FocusSession, now: Long, left: Boolean): FocusResult? {
        if (now >= f.endsAt) return FocusResult(f.minutes, f.minutes)
        if (!left) return null
        val done = ((now - f.startedAt) / 60_000L).toInt().coerceIn(0, f.minutes)
        return FocusResult(done, f.minutes)
    }
}

/** State transitions, one per player action. A function that cannot act returns the state unchanged or null. */
object Actions {
    /** What the first action of [day] brings in: the tribute, and the whole harvest when no habit is due that day. */
    fun arrival(s: GameState, day: LocalDate): Stock =
        Village.tribute(s) + if (Rules.forToday(s.habits, day).isEmpty()) Village.harvest(s) else Stock()

    /**
     * The first action of a day makes it active: [Rules.DAY_EMBERS] embers and tribute come in. The
     * harvest comes in with the habits kept that day; on a day with no habit due, showing up brings it all in.
     */
    fun markActive(s: GameState, day: LocalDate): GameState {
        if (day in s.activeDays) return s
        // The day's embers stay out of [arrival], which the app shows as a notice of its own; the kept habit's notice names them.
        return Piles.receive(s.copy(activeDays = s.activeDays + day), arrival(s, day) + Stock(embers = Rules.DAY_EMBERS))
    }

    /**
     * Ticks a habit for [day] at the time [at]. A timed habit outside its window stays open: a missed
     * window is a missed day, for momentum and the comeback bonus alike. A kept habit brings in its
     * share of the day's harvest, [Rules.TIMED_EMBERS] embers besides when kept in its window, and
     * moves every training queue on by [Training.HABIT_MS]. A habit past its weekly count can still
     * be ticked, for the record and its goal, but pays nothing ([Rules.pays]). A quit habit is kept
     * only through [Quits.confirm] in the evening, so a tap, a reminder or a copy kept to word a
     * promise never keeps it.
     */
    fun checkHabit(s: GameState, habitId: String, day: LocalDate, at: LocalTime? = null, now: Long? = null): GameState {
        if (s.habits.firstOrNull { it.id == habitId }?.quit != false) return s
        return keep(s, habitId, day, at, now)
    }

    /** Keeps [habitId] on [day]: [checkHabit] for a normal habit, [Quits.confirm] for a quit habit. */
    internal fun keep(s: GameState, habitId: String, day: LocalDate, at: LocalTime?, now: Long?): GameState {
        val habit = s.habits.firstOrNull { it.id == habitId } ?: return s
        if (day in habit.doneOn || !Rules.canCheck(habit, at)) return s
        val due = Rules.isDue(habit, day)
        val reward = Rules.pays(s, habit, day)
        val habits = s.habits.map { if (it.id == habitId) it.copy(doneOn = it.doneOn + day) else it }
        val paid = Piles.receive(markActive(s, day), reward).copy(habits = habits)
        val kept = if (due) Deeds.gain(Training.hurry(if (now != null) Training.advance(paid, now) else paid, Training.HABIT_MS)) else paid
        val counted = GiftRules.kept(Keeper.kept(NightWatch.kept(Goals.kept(kept, habit, day), habit, day), day), day)
        return Routines.kept(s, counted, habitId, day, at, now)
    }

    /** A second start while one runs is ignored, so a double tap cannot reset the clock. */
    fun startFocus(s: GameState, minutes: Int, now: Long): GameState =
        if (s.focus != null || minutes <= 0) s else s.copy(focus = FocusSession(minutes, now))

    /** Focus minutes become embers. */
    fun finishFocus(s: GameState, result: FocusResult, day: LocalDate): GameState {
        val held = if (result.finished) s.focusHeld + 1 else s.focusHeld
        val ended = s.copy(focus = null, focusHeld = held)
        val next = Piles.receive(if (result.finished) Deeds.gain(ended) else ended, Stock(embers = Rules.focusReward(result)))
        return if (result.minutesDone > 0) markActive(next, day) else next
    }

    // The village.

    /** Pays for a new building and puts the builders on it. [now] is epoch milliseconds. */
    fun build(s: GameState, kind: Kind, x: Int, z: Int, now: Long): GameState? {
        val cost = kind.levels[0].cost
        if (Village.blockedBuild(s, kind) != null || !s.store.covers(cost) || !Village.fits(s, kind.size, x, z)) return null
        val quick = Onboarding.active(s) && kind == Onboarding.BUILD
        val duration = if (quick) Onboarding.QUICK_MS else kind.levels[0].minutes * 60_000L
        val site = Construction(s.nextId, kind, 1, x, z, duration, length = if (quick) Onboarding.QUICK_MS else null)
        return begin(Deeds.spend(s.copy(store = s.store - cost, nextId = s.nextId + 1)), site, now)
    }

    fun upgrade(s: GameState, id: Int, now: Long): GameState? {
        val b = s.buildings.firstOrNull { it.id == id } ?: return null
        if (Village.blockedUpgrade(s, b) != null) return null
        val cost = b.kind.levels[b.level].cost
        if (!s.store.covers(cost)) return null
        val site = Construction(b.id, b.kind, b.level + 1, b.x, b.z, b.kind.levels[b.level].minutes * 60_000L, upgrade = true)
        return begin(Deeds.spend(s.copy(store = s.store - cost)), site, now)
    }

    private fun begin(s: GameState, site: Construction, now: Long): GameState {
        // Bring the others up to now first, so the new site does not count time that passed before it.
        val moved = advance(s, now)
        return if (site.left <= 0) complete(moved, site) else moved.copy(sites = moved.sites + site, clock = now)
    }

    /**
     * Moves every site on to [now]. Builders work in real time, and [Village.FOCUS_BUILD_SPEED]
     * times faster for the part of the time a focus session ran. Upgraded houses add
     * [Village.buildPercent] on top. Finished sites become buildings. The training queues move on too.
     */
    fun advance(start: GameState, now: Long): GameState {
        val s = Training.advance(start, now)
        if (s.sites.isEmpty() || now <= s.clock) return s
        val f = s.focus
        val focused = if (f == null) 0L else (minOf(now, f.endsAt) - maxOf(s.clock, f.startedAt)).coerceAtLeast(0L)
        // The morning bell's hour ([Festivals.BELL_SPEED]) counts only where no focus session runs: the faster of the two counts.
        val bell = s.bellAt
        val rung = if (bell == null) 0L else (minOf(now, bell + Festivals.BELL_HOUR) - maxOf(s.clock, bell)).coerceAtLeast(0L)
        val both = if (bell == null || f == null) 0L
        else (minOf(now, bell + Festivals.BELL_HOUR, f.endsAt) - maxOf(s.clock, bell, f.startedAt)).coerceAtLeast(0L)
        val work = ((now - s.clock) + focused * (Village.FOCUS_BUILD_SPEED - 1) + ((rung - both) * (Festivals.BELL_SPEED - 1f)).toLong()) *
            Village.buildPercent(s) / 100
        val (done, going) = s.sites.map { it.copy(left = it.left - work) }.partition { it.left <= 0 }
        var next = s.copy(sites = going, clock = now)
        for (c in done) next = complete(next, c)
        return next
    }

    // A new Hearth level lifts the goal buildings' cap, so those with the days kept grow at once.
    private fun complete(s: GameState, c: Construction): GameState {
        val next = if (c.upgrade) s.copy(buildings = s.buildings.map { if (it.id == c.id) it.copy(level = c.level) else it })
        else s.copy(buildings = s.buildings + Building(c.id, c.kind, c.level, c.x, c.z))
        return if (c.kind == Kind.Hall) Goals.levelUp(next) else next
    }

    /** Takes [ms] off the site nearest to done; it is finished at once if that was all it had left. */
    fun hurry(s: GameState, ms: Long): GameState {
        val c = s.sites.minByOrNull { it.left } ?: return s
        val left = c.left - ms
        if (left > 0) return s.copy(sites = s.sites.map { if (it === c) it.copy(left = left) else it })
        return complete(s.copy(sites = s.sites.filterNot { it === c }), c)
    }

    /** Finishes every site at once. Debug builds use it to jump ahead. */
    fun finishAll(s: GameState, now: Long): GameState {
        var next = s.copy(sites = emptyList(), clock = now)
        for (c in s.sites) next = complete(next, c)
        return next
    }

    /** Milliseconds until [c] is done in [s] if nobody focuses, or if a session runs the whole time. */
    fun timeLeft(s: GameState, c: Construction, focusing: Boolean): Long {
        val real = (c.left * 100 + Village.buildPercent(s) - 1) / Village.buildPercent(s)
        return if (focusing) (real + Village.FOCUS_BUILD_SPEED - 1) / Village.FOCUS_BUILD_SPEED else real
    }

    /** Lays wall on every free tile of [tiles] at once; walls need no builders. Null when any tile is blocked. */
    fun buildWalls(s: GameState, tiles: List<Pair<Int, Int>>): GameState? {
        if (Walls.blockedLine(s, tiles) != null) return null
        val new = tiles.distinct().filter { (x, z) -> Walls.at(s, x, z) == null }.map { (x, z) -> Wall(x, z) }
        return s.copy(store = s.store - Walls.cost(s, tiles), walls = s.walls + new)
    }

    /** Raises each of [walls] one level at once. Null when one cannot go up or the store is short. */
    fun upgradeWalls(s: GameState, walls: List<Wall>): GameState? {
        val cost = Walls.upgradeCost(walls)
        if (Walls.blockedUpgrade(s, walls) != null || !s.store.covers(cost)) return null
        val up = walls.map { it.x to it.z }.toSet()
        return s.copy(store = s.store - cost, walls = s.walls.map { if (it.x to it.z in up) it.copy(level = it.level + 1) else it })
    }

    /** Takes a wall tile down. Nothing is paid back. */
    fun removeWall(s: GameState, x: Int, z: Int): GameState = s.copy(walls = s.walls.filterNot { it.x == x && it.z == z })

    /** Moves a building, or the site of a new one. An upgrade under way moves with its building. */
    fun move(s: GameState, id: Int, x: Int, z: Int): GameState? {
        val size = s.buildings.firstOrNull { it.id == id }?.kind?.size ?: s.sites.firstOrNull { it.id == id }?.kind?.size ?: return null
        if (!Village.fits(s, size, x, z, except = id)) return null
        return s.copy(
            buildings = s.buildings.map { if (it.id == id) it.copy(x = x, z = z) else it },
            sites = s.sites.map { if (it.id == id) it.copy(x = x, z = z) else it },
        )
    }

    /** Why [t] cannot be queued now, or null ([Training.blocked]). */
    fun blockedTrain(s: GameState, t: Troop): String? = Training.blocked(s, t)

    /** Pays for [t] and queues it at its building; it reaches the camps after its training time. */
    fun train(s: GameState, t: Troop, now: Long): GameState? = Training.train(s, t, now)

    fun blockedResearch(s: GameState, t: Troop): String? {
        val now = Village.troopLevel(s, t)
        return when {
            Village.researchGate(s, t, now) != null -> Village.researchGate(s, t, now)
            !s.store.covers(Village.research(s, t, now)) -> "Needs ${Village.research(s, t, now).describe()}"
            else -> null
        }
    }

    fun research(s: GameState, t: Troop): GameState? {
        if (blockedResearch(s, t) != null) return null
        val now = Village.troopLevel(s, t)
        return s.copy(store = s.store - Village.research(s, t, now), troopLevels = s.troopLevels + (t to now + 1))
    }

    /**
     * After an attack: spoils, stars, the target taken, and every troop sent in gone from the camps.
     * Spoils that do not fit the store wait in the piles ([Piles.receive]).
     */
    fun settleRaid(start: GameState, targetId: String, r: BattleResult): GameState {
        val t = Campaign.target(targetId) ?: return start
        val s = Deeds.spend(start)
        val spoils = Campaign.spoils(s, t, r)
        if (Incursions.isOne(targetId)) {
            // A blight camp leaves no mark on the campaign: no stars, nothing taken, only broken for the week.
            val army = Troop.entries.associateWith { ((s.army[it] ?: 0) - (r.spent[it] ?: 0)).coerceAtLeast(0) }.filterValues { it > 0 }
            return Incursions.settle(Piles.receive(s.copy(army = army, spells = Spells.spend(s, r.cast).spells), spoils), targetId, r.stars)
        }
        val best = maxOf(s.stars[targetId] ?: 0, r.stars)
        val army = Troop.entries.associateWith { ((s.army[it] ?: 0) - (r.spent[it] ?: 0)).coerceAtLeast(0) }.filterValues { it > 0 }
        return Piles.receive(
            s.copy(
                stars = s.stars + (targetId to best),
                taken = if (r.stars > 0 && !t.repeatable) s.taken + targetId else s.taken,
                army = army,
                spells = Spells.spend(s, r.cast).spells,
            ),
            spoils,
        )
    }

    /**
     * A held defence pays once a day, by how much of the village stands, and moves the ladder
     * ([Defence.settle]). Nothing breaks and no troop is spent, win or lose.
     */
    fun settleDefence(
        before: GameState, day: LocalDate, held: Boolean, sprung: Set<Int> = emptySet(), standing: Float = 1f, whole: Boolean = true,
    ): GameState {
        // A defence without a tower is refused before the wisp or a trap is spent.
        if (Defence.blocked(before) != null) return before
        return Defence.settle(Traps.spend(NightWatch.spend(before), sprung), day, Outcome(held, standing, whole))
    }

    /** After the daily defence [b], held or not. */
    fun settleDefence(before: GameState, day: LocalDate, b: Battle): GameState {
        val o = Defence.outcome(b)
        return settleDefence(before, day, o.held, b.sprung, o.standing, o.whole)
    }

    // Editing. None of these touch the village: a deleted habit keeps everything it already earned.

    /**
     * Adds or edits a habit. A new habit starts its history on [day]. A new goal puts its building in
     * the village at once, and a new quit habit its cairn ([Cairns]).
     */
    fun saveHabit(s: GameState, habit: Habit, day: LocalDate? = null): GameState {
        val old = s.habits.firstOrNull { it.id == habit.id }
        if (old == null) {
            val made = Quits.shape(s, habit.copy(name = habit.name.trim(), window = habit.window?.fitted(), smallestVersion = null, routine = Routines.clean(habit.routine), since = habit.since ?: day))
            return Cairns.settle(Goals.settle(s, s.copy(habits = s.habits + made)))
        }
        // The editor never carries history: the days already done, slipped and held stay with the habit, and so does its kind.
        val kept = Quits.shape(
            s,
            habit.copy(
                name = habit.name.trim(), doneOn = old.doneOn, window = habit.window?.fitted(), grown = old.grown, askedOn = old.askedOn,
                smallestVersion = null, routine = Routines.clean(habit.routine), since = old.since,
                kind = old.kind, slipped = old.slipped, urges = old.urges,
            ),
        )
        return Cairns.settle(Goals.settle(s, s.copy(habits = s.habits.map { if (it.id == habit.id) kept else it })))
    }

    /**
     * Adds or edits the quit habit [quit] and, when [replacement] is given, first adds that normal
     * habit, made on the spot, as what the owner does instead when the urge comes.
     */
    fun saveQuit(s: GameState, quit: Habit, replacement: Habit?, day: LocalDate? = null): GameState {
        if (replacement == null || replacement.name.isBlank() || replacement.quit) return saveHabit(s, quit, day)
        val made = saveHabit(s, replacement, day)
        return saveHabit(made, quit.copy(replacement = replacement.id), day)
    }

    /**
     * Deletes a habit. A quit habit's cairn goes with it, and a quit habit whose replacement it was
     * keeps working and asks for a new one the next time its editor opens.
     */
    fun deleteHabit(s: GameState, id: String): GameState {
        val left = s.habits.filterNot { it.id == id }.map { if (it.replacement == id) it.copy(replacement = null) else it }
        val urge = s.urge?.takeIf { u -> left.any { it.id == u.habit } }
        return Cairns.settle(Goals.settle(s, s.copy(habits = left, urge = urge)))
    }

    /**
     * Puts the habits [ids] names in that order, in the places they held in the list. The others
     * keep their places: the Today list leaves out the habits whose window is open, so the owner
     * sorts only the ones shown. The list's order is the Today list's order.
     */
    fun sortHabits(s: GameState, ids: List<String>): GameState {
        val byId = s.habits.associateBy { it.id }
        val named = ids.toSet()
        if (named.size != ids.size || named.any { it !in byId }) return s
        val next = ids.map(byId::getValue).iterator()
        return s.copy(habits = s.habits.map { if (it.id in named) next.next() else it })
    }
}

/** Where a new village starts. */
object Start {
    /**
     * A fresh install: only the Hearth with one builder, no loose troops, and enough stock to
     * build an army camp, a workshop, four clay brutes, a dew catcher, and a house for the builder.
     */
    fun village(): GameState {
        val hallX = (Village.SIZE - 3) / 2
        return GameState(
            buildings = listOf(Building(1, Kind.Hall, 1, hallX, hallX)),
            store = Stock(food = 130, timber = 160, embers = 40),
            army = emptyMap(),
            nextId = 2,
        )
    }
}
