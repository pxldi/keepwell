package app.keepwell.core

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * A kind of keepsake: a decoration that marks a milestone (PLAN.md, Keepsakes). [size] is its square
 * footprint in tiles. The names are part of the save format.
 */
@Serializable
enum class KeepsakeKind(
    val label: String,
    val size: Int,
    /** Paid in embers, from the store and then from the ember pile. */
    val price: Int,
    /** The milestone, as the build sheet says it. */
    val milestone: String,
    val blurb: String,
    val model: String,
) {
    Statue(
        "Statue", 1, 200, "Keep one habit 30 days in a row",
        "A statue for a habit kept 30 days in a row. Its name is carved on the plinth.", "keepsake_statue",
    ),
    Fountain(
        "Fountain", 2, 150, "Keep every habit on every day it asks, Monday to Sunday",
        "A fountain for the first week with every habit kept on every day it asked for.", "keepsake_fountain",
    ),
    Banner(
        "Focus banner", 1, 300, "Hold ${Keepsakes.BANNER_SESSIONS} focus sessions to the end",
        "A banner for ${Keepsakes.BANNER_SESSIONS} focus sessions held to the end.", "keepsake_banner",
    ),
    Arch(
        "Lantern arch", 2, 400, "Keep a whole routine on ${Keepsakes.ARCH_DAYS} days",
        "An arch of lanterns for a routine kept whole on ${Keepsakes.ARCH_DAYS} days.", "keepsake_arch",
    ),
}

/**
 * A keepsake the owner bought. [x] and [z] are its corner tile while it stands in the village, or null
 * while it is put away. A statue keeps the [habit] it was earned with and that habit's [name] as it was
 * when bought, so it outlives the habit.
 */
@Serializable
data class Keepsake(
    val kind: KeepsakeKind,
    val habit: String? = null,
    val name: String? = null,
    val x: Int? = null,
    val z: Int? = null,
) {
    val placed: Boolean get() = x != null && z != null
}

/** A keepsake the owner may buy: its kind, and for a statue the habit that earned it. */
data class Earned(val kind: KeepsakeKind, val habit: Habit? = null) {
    val label: String get() = if (habit != null) "${kind.label} of ${habit.name}" else kind.label
}

/**
 * Keepsakes: decorations unlocked by milestones in habits and focus and bought with embers. They add
 * no power. Battles never see them ([Battle] takes only buildings, walls and traps), so raiders walk
 * through them. Bought is kept for good: a keepsake is never taken away, only put away and placed again.
 */
object Keepsakes {
    const val STATUE_RUN = 30
    const val BANNER_SESSIONS = 100
    const val ARCH_DAYS = 14

    /** Every keepsake the milestones reached so far allow, bought or not. Statues come one per habit. */
    fun earned(s: GameState, today: LocalDate): List<Earned> = buildList {
        for (h in s.habits) if (!h.quit && bestRun(h) >= STATUE_RUN) add(Earned(KeepsakeKind.Statue, h))
        if (fullWeek(s, today)) add(Earned(KeepsakeKind.Fountain))
        if (s.focusHeld >= BANNER_SESSIONS) add(Earned(KeepsakeKind.Banner))
        if (routineDays(s) >= ARCH_DAYS) add(Earned(KeepsakeKind.Arch))
    }

    /** What is earned and not bought yet. */
    fun forSale(s: GameState, today: LocalDate): List<Earned> = earned(s, today).filter { e -> !owns(s, e) }

    fun owns(s: GameState, e: Earned): Boolean =
        s.keepsakes.any { it.kind == e.kind && (e.kind != KeepsakeKind.Statue || it.habit == e.habit?.id) }

    /** How far the owner is along [kind]'s milestone, as done and needed, or null for one that is all or nothing. */
    fun progress(s: GameState, kind: KeepsakeKind): Pair<Int, Int>? = when (kind) {
        KeepsakeKind.Statue -> minOf(s.habits.filter { !it.quit }.maxOfOrNull { bestRun(it) } ?: 0, STATUE_RUN) to STATUE_RUN
        KeepsakeKind.Fountain -> null
        KeepsakeKind.Banner -> minOf(s.focusHeld, BANNER_SESSIONS) to BANNER_SESSIONS
        KeepsakeKind.Arch -> minOf(routineDays(s), ARCH_DAYS) to ARCH_DAYS
    }

    /** The embers the owner can pay with: the store and the pile by the ember chest. */
    fun embers(s: GameState): Int = s.store.embers + s.pile.embers

    /** Why [e] cannot be bought now, or null. */
    fun blocked(s: GameState, e: Earned, today: LocalDate): String? = when {
        owns(s, e) -> "Already yours"
        e !in earned(s, today) -> e.kind.milestone
        embers(s) < e.kind.price -> "Needs ${e.kind.price - embers(s)} more embers"
        else -> null
    }

    /**
     * Buys [e] and puts it away, ready to place. The price comes from the store first and the rest
     * from the ember pile, so embers that did not fit the store still count. Null when it cannot be bought.
     */
    fun buy(s: GameState, e: Earned, today: LocalDate): GameState? {
        if (blocked(s, e, today) != null) return null
        val fromStore = minOf(s.store.embers, e.kind.price)
        val fromPile = e.kind.price - fromStore
        val bought = Keepsake(e.kind, e.habit?.id, e.habit?.name)
        return s.copy(
            store = s.store - Stock(embers = fromStore),
            pile = s.pile - Stock(embers = fromPile),
            keepsakes = s.keepsakes + bought,
        )
    }

    /** The keepsakes bought and put away, waiting to be placed. */
    fun stored(s: GameState): List<Keepsake> = s.keepsakes.filter { !it.placed }

    /** The keepsake standing on tile ([x], [z]), or null. */
    fun at(s: GameState, x: Int, z: Int): Keepsake? = s.keepsakes.firstOrNull { k ->
        val kx = k.x ?: return@firstOrNull false
        val kz = k.z ?: return@firstOrNull false
        x in kx until kx + k.kind.size && z in kz until kz + k.kind.size
    }

    /** True when [k] could stand with its corner on ([x], [z]): on open ground and clear of everything. */
    fun fits(s: GameState, k: Keepsake, x: Int, z: Int): Boolean =
        Village.fits(s.copy(keepsakes = s.keepsakes - k), k.kind.size, x, z)

    /** Places the put-away keepsake [k] with its corner on ([x], [z]). Null when it does not fit. */
    fun place(s: GameState, k: Keepsake, x: Int, z: Int): GameState? {
        val i = s.keepsakes.indexOf(k).takeIf { it >= 0 } ?: return null
        if (k.placed || !fits(s, k, x, z)) return null
        return s.copy(keepsakes = s.keepsakes.toMutableList().also { it[i] = k.copy(x = x, z = z) })
    }

    /** Moves the keepsake on ([x], [z]) so its corner is on ([toX], [toZ]). Null when nothing is there or it does not fit. */
    fun move(s: GameState, x: Int, z: Int, toX: Int, toZ: Int): GameState? {
        val k = at(s, x, z) ?: return null
        if (!fits(s, k, toX, toZ)) return null
        val i = s.keepsakes.indexOf(k)
        return s.copy(keepsakes = s.keepsakes.toMutableList().also { it[i] = k.copy(x = toX, z = toZ) })
    }

    /** Puts the keepsake on ([x], [z]) away. It stays the owner's and can be placed again for nothing. */
    fun putAway(s: GameState, x: Int, z: Int): GameState {
        val k = at(s, x, z) ?: return s
        val i = s.keepsakes.indexOf(k)
        return s.copy(keepsakes = s.keepsakes.toMutableList().also { it[i] = k.copy(x = null, z = null) })
    }

    /** The longest run of days [h] was kept in a row. */
    fun bestRun(h: Habit): Int = h.doneOn.filter { it.minusDays(1) !in h.doneOn }.maxOfOrNull { start ->
        var n = 0
        var d = start
        while (d in h.doneOn) { n++; d = d.plusDays(1) }
        n
    } ?: 0

    /**
     * True when some whole week, Monday to Sunday and over before [today], had every habit of that
     * week kept on every day it asked for: a daily habit all seven days, a weekly one its count. A
     * habit counts for a week when it was made by that Monday; the week needs at least one.
     */
    fun fullWeek(s: GameState, today: LocalDate): Boolean {
        val first = s.habits.flatMap { it.doneOn }.minOrNull() ?: return false
        val thisWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        var monday = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        while (monday.isBefore(thisWeek)) {
            val days = (0L..6L).map { monday.plusDays(it) }.toSet()
            val habits = s.habits.filter { h -> h.since == null || !h.since.isAfter(monday) }
            val kept = habits.isNotEmpty() && habits.all { h ->
                val n = h.doneOn.count { it in days }
                when (val sc = h.schedule) {
                    Schedule.Daily -> n >= 7
                    is Schedule.TimesPerWeek -> n >= sc.times
                }
            }
            if (kept) return true
            monday = monday.plusWeeks(1)
        }
        return false
    }

    /** The days on which some routine was kept whole. */
    fun routineDays(s: GameState): Int = Routines.cues(s).flatMap { cue ->
        val habits = Routines.of(s, cue)
        habits.first().doneOn.filter { d -> Routines.complete(s, cue, d) }
    }.toSet().size
}
