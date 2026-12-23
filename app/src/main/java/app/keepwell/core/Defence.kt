@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate
import kotlin.random.Random

/**
 * The defence ladder. Each held defence takes it one [step] up, to [Defence.TOP]; a lost one takes
 * it one step down, once a day ([fellOn]), and takes nothing else.
 */
@Serializable
data class Ladder(val step: Int = 0, val fellOn: LocalDate? = null)

/** How a defence ended: [held] while the Hearth stands, [standing] the share of building health left, [whole] for an untouched Hearth. */
data class Outcome(val held: Boolean, val standing: Float, val whole: Boolean)

/**
 * The daily defence beyond its waves ([Campaign.WAVES]): the sides the raiders come from, the
 * ladder that makes a streak of held defences harder and better paid, and what a defence pays by
 * how much of the village still stands.
 */
object Defence {
    /** The top step of the ladder. */
    const val TOP = 5

    /** Each step makes every raider this much stronger, in health and damage. */
    const val STEP_STRENGTH = 0.04f

    /** Each step adds this share of the base pay. */
    const val STEP_PAY = 0.2f

    /** An untouched Hearth adds this share of the base pay. */
    const val WHOLE_BONUS = 0.25f

    /**
     * Holding at all pays this share of the base; the share of the village left standing adds up to
     * one more. The ladder settles where about half the defences hold, so a held one pays more
     * than the old flat reward did and the playthrough's defence income stays near the old
     * (PlaythroughTest's Varn, Flame and nest days, which move by days for a change of 0.03).
     */
    const val HELD_SHARE = 0.75f

    /** How many sides the raiders come from at Hearth [level]: two, and three from Flame on. */
    fun sides(level: Int) = if (level >= 4) 3 else 2

    /** The sides raiders come from on [day] (an epoch day), so a village has to hold all round. */
    fun edges(level: Int, day: Long): List<Int> = (0..3).shuffled(Random(day * 31 + level)).take(sides(level)).sorted()

    fun strength(step: Int): Float = 1f + STEP_STRENGTH * step.coerceIn(0, TOP)

    /**
     * The buildings that make a defence possible: they shoot raiders on foot. An air post shoots
     * only fliers, and every wave opens with raiders on foot, so it does not count.
     */
    val SHOOTERS = setOf(Kind.Tower, Kind.Mortar)

    /** True while the defence of [day] can still be fought and still pays. */
    fun waits(s: GameState, day: LocalDate): Boolean = s.defendedOn != day && blocked(s) == null

    /** Why the daily defence is not offered, or null. It waits for a finished tower; a site does not count. */
    fun blocked(s: GameState): String? = if (s.buildings.none { it.kind in SHOOTERS }) "Build a tower first" else null

    /** How a finished (or called off) defence came out. A defence called off has not been held. */
    fun outcome(b: Battle): Outcome {
        val counted = b.structures.filter { it.site.hp > 0 && !it.site.wall }
        val left = counted.sumOf { it.hp.coerceAtLeast(0) }
        val full = counted.sumOf { it.site.hp }
        val hearth = b.structures.firstOrNull { it.site.main }
        return Outcome(
            held = b.holding && !b.retreated,
            standing = if (full == 0) 1f else left.toFloat() / full,
            whole = hearth != null && hearth.hp >= hearth.site.hp,
        )
    }

    /**
     * What a held defence at Hearth [age] pays before the ladder and the damage: iron and food by
     * level. It pays one iron more than the old flat reward, because a held defence leaves only
     * 15 to 40% of the village standing and the troop research the marsh needs is paid in iron
     * (PlaythroughTest's nest day). A higher [HELD_SHARE] brings Varn before Flame is open instead.
     */
    fun base(age: Int) = Stock(iron = 2 + age, food = 10 * age)

    /**
     * What a held defence pays on ladder [step]: [HELD_SHARE] of the base and [standing] more, with
     * [WHOLE_BONUS] more when the Hearth took no blow, and all of it [STEP_PAY] more on each step.
     */
    fun reward(age: Int, step: Int, standing: Float = 1f, whole: Boolean = true): Stock {
        val share = (1f + STEP_PAY * step.coerceIn(0, TOP)) * (HELD_SHARE + standing.coerceIn(0f, 1f) + if (whole) WHOLE_BONUS else 0f)
        return base(age).share(share)
    }

    /** The most a defence pays today: nothing broken on the ladder's step. */
    fun most(s: GameState): Stock = reward(Village.hearth(s), s.ladder.step)

    /**
     * After a defence: the first held one of [day] pays and climbs a step; a loss before that steps
     * down once. Nothing else is taken, and a defence after the paid one changes nothing.
     */
    fun settle(s: GameState, day: LocalDate, o: Outcome): GameState {
        if (s.defendedOn == day) return s
        val l = s.ladder
        if (!o.held) {
            return if (l.step == 0 || l.fellOn == day) s else s.copy(ladder = Ladder(l.step - 1, day))
        }
        val pay = reward(Village.hearth(s), l.step, o.standing, o.whole)
        // What the store cannot hold waits in a pile ([Piles]).
        return Piles.receive(s, pay).copy(defendedOn = day, banners = s.banners + 1, ladder = l.copy(step = minOf(TOP, l.step + 1)))
    }
}
