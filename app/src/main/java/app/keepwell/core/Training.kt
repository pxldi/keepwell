package app.keepwell.core

import kotlinx.serialization.Serializable

/**
 * What one training building has queued: troops at the workshop, the stoneworks and the lantern
 * loft, spells at the ember shrine. The first in line trains, the rest wait. [left] is how much of
 * the first one's time is still to go, in milliseconds.
 */
@Serializable
data class Queue(val troops: List<Troop> = emptyList(), val spells: List<Spell> = emptyList(), val left: Long = 0L) {
    val isEmpty: Boolean get() = troops.isEmpty() && spells.isEmpty()
    val size: Int get() = troops.size + spells.size
}

/**
 * Training takes real time, as in Clash of Clans (roadmap C4). Each training building has its own
 * queue and they all train at once. Troops and spells are paid when they join a queue and paid back
 * when taken off it. The queues run on the clock while the app is closed, faster while a focus
 * session runs, and every kept habit moves them on [HABIT_MS]. On the first-run tour every troop
 * takes only [QUICK_MS], so the tour's fight is not kept waiting.
 */
object Training {
    /** The buildings that train troops, in the order the Army screen lists them. */
    val TROOP_KINDS = listOf(Kind.Barracks, Kind.Stoneworks, Kind.Loft)

    /** How far every queue moves on when a habit is kept that pays. */
    const val HABIT_MS = 15 * 60_000L

    /** Queues train this many times faster while a focus session runs. */
    const val FOCUS_SPEED = 3

    /** How long a troop takes while the first-run tour runs. */
    const val QUICK_MS = 3_000L

    fun time(s: GameState, t: Troop): Long = if (Onboarding.active(s)) QUICK_MS else t.seconds * 1000L

    fun time(s: GameState, sp: Spell): Long = if (Onboarding.active(s)) QUICK_MS else sp.seconds * 1000L

    fun queue(s: GameState, k: Kind): Queue = s.queues[k] ?: Queue()

    /** Camp space the queued troops will take. */
    fun queuedSpace(s: GameState): Int = s.queues.values.sumOf { q -> q.troops.sumOf { it.space } }

    /** Spells waiting at the shrine. */
    fun queuedSpells(s: GameState): Int = queue(s, Kind.Shrine).spells.size

    fun queued(s: GameState, t: Troop): Int = queue(s, t.building).troops.count { it == t }

    fun busy(s: GameState): Boolean = s.queues.values.any { !it.isEmpty }

    /** Milliseconds of work still queued at [k] if nobody focuses, the first in line's part counted as it stands. */
    fun timeLeft(s: GameState, k: Kind): Long {
        val q = queue(s, k)
        if (q.isEmpty) return 0L
        return q.left + q.troops.drop(1).sumOf { time(s, it) } + q.spells.drop(1).sumOf { time(s, it) }
    }

    /** The longest queue's time left: when the last troop or spell queued now is done. */
    fun allDone(s: GameState): Long = s.queues.keys.maxOfOrNull { timeLeft(s, it) } ?: 0L

    /** True when the camps are full and the last troop is in: time to attack. */
    fun armyReady(s: GameState): Boolean = Village.used(s) > 0 && Village.used(s) >= Village.space(s)

    /** Camp places left for new troops: the camps' space less the army and the troops in training. */
    fun freeSpace(s: GameState): Int = Village.space(s) - Village.used(s) - queuedSpace(s)

    /**
     * What the Army sheet says once under its camp bar when no troop that can be trained fits, or
     * null while one still does. The advice names what brings more room, and is left out when every
     * camp is already at its best.
     */
    fun roomNote(s: GameState): String? {
        val trainable = Troop.entries.filter { Village.level(s, it.building) >= it.level }
        if (trainable.isEmpty() || trainable.any { it.space <= freeSpace(s) }) return null
        return listOfNotNull("The camps are full.", campAdvice(s)).joinToString(" ")
    }

    /** What brings the army more room, or null when every camp the village may have stands at its best level. */
    fun campAdvice(s: GameState): String? {
        val camps = s.buildings.filter { it.kind == Kind.Camp }
        val rising = s.sites.filter { it.kind == Kind.Camp }
        return when {
            rising.isNotEmpty() -> "The camp the builders are on brings more."
            Village.count(s, Kind.Camp) < Village.maxCount(s, Kind.Camp) ->
                if (camps.isEmpty()) "Build an army camp for more room." else "Build another army camp for more room."
            camps.any { it.level < Village.maxLevel(s, Kind.Camp) } -> "Upgrade an army camp for more room."
            else -> laterHearth(s, Kind.Camp, camps.size, camps.minOfOrNull { it.level } ?: 0)?.let { "More room at ${Village.hearthTitle(it)}." }
        }
    }

    /** The first Hearth level above the village's that allows more than [count] of [k] or a level above [level], or null. */
    fun laterHearth(s: GameState, k: Kind, count: Int, level: Int): Int? =
        (Village.hearth(s) + 1..k.counts.size).firstOrNull { h -> k.counts[h - 1] > count || k.maxLevel[h - 1] > level }

    /** Why [t] cannot be queued now, or null. */
    fun blocked(s: GameState, t: Troop): String? {
        val have = Village.level(s, t.building)
        return when {
            have == 0 && t.level == 1 -> "Build ${aOrAn(t.building.label.lowercase())} first"
            have == 0 -> "Needs ${aOrAn(t.building.label.lowercase())} at level ${t.level}"
            have < t.level -> "Needs ${t.building.label.lowercase()} level ${t.level}"
            t.space > freeSpace(s) -> if (freeSpace(s) <= 0) "No room in the camps" else "Needs ${t.space} camp places, ${freeSpace(s)} free"
            !s.store.covers(t.cost) -> "Not enough ${t.cost.parts.first { (r, n) -> s.store[r] < n }.first.label}"
            else -> null
        }
    }

    /** Pays for [t] and puts it at the back of its building's queue. */
    fun train(s: GameState, t: Troop, now: Long): GameState? {
        if (blocked(s, t) != null) return null
        val at = start(s, now)
        val q = queue(at, t.building)
        val next = if (q.isEmpty) Queue(troops = listOf(t), left = time(at, t)) else q.copy(troops = q.troops + t)
        return at.copy(store = at.store - t.cost, queues = at.queues + (t.building to next))
    }

    /** Takes the last [t] off its queue and pays it back. A troop already training loses its time so far. */
    fun cancel(s: GameState, t: Troop, now: Long): GameState? {
        val at = start(s, now)
        val q = queue(at, t.building)
        val i = q.troops.lastIndexOf(t)
        if (i < 0) return null
        val rest = q.troops.toMutableList().apply { removeAt(i) }
        val left = if (i == 0) rest.firstOrNull()?.let { time(at, it) } ?: 0L else q.left
        return Piles.receive(at.copy(queues = at.queues + (t.building to Queue(troops = rest, left = left))), t.cost)
    }

    /** Pays for [sp] and puts it at the back of the shrine's queue. Checks are [Spells.blocked]. */
    fun brew(s: GameState, sp: Spell, now: Long): GameState {
        val at = start(s, now)
        val q = queue(at, Kind.Shrine)
        val next = if (q.isEmpty) Queue(spells = listOf(sp), left = time(at, sp)) else q.copy(spells = q.spells + sp)
        return at.copy(store = at.store - Stock(embers = sp.cost), queues = at.queues + (Kind.Shrine to next))
    }

    fun cancel(s: GameState, sp: Spell, now: Long): GameState? {
        val at = start(s, now)
        val q = queue(at, Kind.Shrine)
        val i = q.spells.lastIndexOf(sp)
        if (i < 0) return null
        val rest = q.spells.toMutableList().apply { removeAt(i) }
        val left = if (i == 0) rest.firstOrNull()?.let { time(at, it) } ?: 0L else q.left
        return Piles.receive(at.copy(queues = at.queues + (Kind.Shrine to Queue(spells = rest, left = left))), Stock(embers = sp.cost))
    }

    // Brings the queues to now before one changes, so a new first in line does not count time that passed before it.
    private fun start(s: GameState, now: Long): GameState {
        val moved = advance(s, now)
        return if (moved.trainedAt < now) moved.copy(trainedAt = now) else moved
    }

    /**
     * Moves every queue on to [now]: real time, and [FOCUS_SPEED] times faster for the part of it a
     * focus session ran. Finished troops go to the camps and finished spells to the shrine.
     */
    fun advance(s: GameState, now: Long): GameState {
        if (now <= s.trainedAt || !busy(s)) return s
        val f = s.focus
        val focused = if (f == null) 0L else (minOf(now, f.endsAt) - maxOf(s.trainedAt, f.startedAt)).coerceAtLeast(0L)
        return run(s.copy(trainedAt = now), (now - s.trainedAt) + focused * (FOCUS_SPEED - 1))
    }

    /** Moves every queue on by [ms], as a kept habit does. */
    fun hurry(s: GameState, ms: Long): GameState = if (busy(s)) run(s, ms) else s

    /** Finishes every queue at once. Debug builds use it to jump ahead. */
    fun finishAll(s: GameState): GameState = if (busy(s)) run(s, Long.MAX_VALUE / 4) else s

    /**
     * Save version 8 split the one workshop into training buildings. A file from before keeps every
     * troop and spell it could train: its workshop, shrine, stoneworks and lantern loft stand at the
     * levels that open them, as far as the Hearth allows. A building that finds no free spot is
     * paid out instead, so it can be built later.
     */
    fun migrate(start: GameState): GameState {
        var s = start
        val hearth = Village.hearth(s)
        val workshop = Village.level(s, Kind.Barracks)
        if (workshop > 0) {
            // What the old workshop opened: every troop by Hearth level, and the heavy ones from its level 2.
            val foot = when {
                hearth >= 3 -> 3
                hearth >= 2 -> 2
                else -> 1
            }
            s = raise(s, Kind.Barracks, foot)
            if (workshop >= 2) {
                s = raise(s, Kind.Stoneworks, if (hearth >= 5) 2 else 1)
                if (hearth >= 4) s = raise(s, Kind.Loft, 1)
            }
        }
        if (Village.level(s, Kind.Shrine) > 0) s = raise(s, Kind.Shrine, Spell.entries.filter { hearth >= it.shrine + 1 }.maxOfOrNull { it.shrine } ?: 1)
        return s
    }

    // Puts [k] at [level] at least, within what the Hearth allows: the best one raised, or a new one at a free spot.
    private fun raise(s: GameState, k: Kind, level: Int): GameState {
        val top = minOf(level, Village.maxLevel(s, k))
        if (top <= 0) return s
        val best = s.buildings.filter { it.kind == k }.maxByOrNull { it.level }
        if (best != null) return if (best.level >= top) s else s.copy(buildings = s.buildings.map { if (it.id == best.id) it.copy(level = top) else it })
        val spot = Village.freeSpot(s, k) ?: return Piles.receive(s, k.levels.take(top).fold(Stock()) { a, l -> a + l.cost })
        return s.copy(buildings = s.buildings + Building(s.nextId, k, top, spot.first, spot.second), nextId = s.nextId + 1)
    }

    private fun run(s: GameState, work: Long): GameState {
        var army = s.army
        var spells = s.spells
        val queues = s.queues.mapValues { (_, q0) ->
            var q = q0
            var w = work
            while (!q.isEmpty && w >= q.left) {
                w -= q.left
                if (q.troops.isNotEmpty()) {
                    val t = q.troops.first()
                    army = army + (t to (army[t] ?: 0) + 1)
                    val rest = q.troops.drop(1)
                    q = Queue(troops = rest, left = rest.firstOrNull()?.let { time(s, it) } ?: 0L)
                } else {
                    val sp = q.spells.first()
                    spells = spells + (sp to (spells[sp] ?: 0) + 1)
                    val rest = q.spells.drop(1)
                    q = Queue(spells = rest, left = rest.firstOrNull()?.let { time(s, it) } ?: 0L)
                }
            }
            if (q.isEmpty) Queue() else q.copy(left = q.left - w)
        }.filterValues { !it.isEmpty }
        return s.copy(army = army, spells = spells, queues = queues)
    }
}
