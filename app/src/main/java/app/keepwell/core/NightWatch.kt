@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate
import java.time.LocalTime

/**
 * The night watch. [on] is the last night a bedtime habit was kept; [wisp] is true while a free
 * lantern wisp waits to join the next defence.
 */
@Serializable
data class Watch(val on: LocalDate? = null, val wisp: Boolean = false)

/**
 * A timed event from docs/CONTENT.md: keeping a bedtime habit in its window ("in bed by 23:00")
 * brings lantern wisps that guard the village through the night, and the next defence starts with
 * a free wisp. A missed window is a missed day, as for every timed habit, and brings no wisps.
 */
object NightWatch {
    /** A timed habit whose target time is this late or later counts as a bedtime habit. */
    val BEDTIME: LocalTime = LocalTime.of(20, 0)

    /** The wisps stay over the village until this time the next morning. */
    val DAWN: LocalTime = LocalTime.of(7, 0)

    /** How many wisps float round the Hearth on a watched night. Only one joins the defence. */
    const val GUARDS = 3

    val MODEL = Models.unit(UnitKind.Wisp)

    fun bedtime(h: Habit): Boolean = h.window?.at?.let { !it.isBefore(BEDTIME) } ?: false

    /** [habit] was kept on [day]: a bedtime habit sets the watch and leaves a wisp for the next defence. */
    fun kept(s: GameState, habit: Habit, day: LocalDate): GameState =
        if (!bedtime(habit)) s else s.copy(watch = Watch(on = day, wisp = true))

    /** True while the wisps of a kept bedtime habit guard the village: from the keeping until [DAWN]. */
    fun watching(s: GameState, day: LocalDate, at: LocalTime): Boolean {
        val on = s.watch.on ?: return false
        return on == day || (on == day.minusDays(1) && at.isBefore(DAWN))
    }

    /**
     * The free wisp, hovering by the Hearth, when one is waiting. It fights at the forge's wisp level,
     * and the bell tower's watch ([Goals.watch]) makes it as much tougher as it makes the towers hit
     * harder. Without a bell tower it is as strong as it always was.
     */
    fun posts(s: GameState): List<Post> {
        if (!s.watch.wisp) return emptyList()
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall } ?: return emptyList()
        val boost = 1f + Goals.watch(s) / 100f
        return listOf(Post(UnitKind.Wisp, hall.cx, hall.cz + hall.kind.size / 2f + 0.8f, Village.troopLevel(s, Troop.Wisp), Troop.Wisp, boost))
    }

    /** A defence was fought, held or not: the free wisp has had its turn. */
    fun spend(s: GameState): GameState = if (s.watch.wisp) s.copy(watch = s.watch.copy(wisp = false)) else s

    /** The wisps over the Hearth's corners while the watch lasts. */
    fun props(s: GameState, day: LocalDate, at: LocalTime): List<Prop> {
        if (!watching(s, day, at)) return emptyList()
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall } ?: return emptyList()
        val n = hall.kind.size.toFloat()
        val spots = listOf(hall.x - 0.6f to hall.z + n + 0.6f, hall.x + n + 0.6f to hall.z + n + 0.6f, hall.x + n + 0.6f to hall.z - 0.6f)
        return spots.take(GUARDS).mapIndexed { i, (x, z) -> Prop(MODEL, x, z, turn = 120f * i) }
    }

}
