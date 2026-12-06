@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

/** The blight camps of the week [week] that the owner already broke. */
@Serializable
data class Blight(val week: LocalDate? = null, val cleared: Set<Int> = emptySet())

/**
 * Roadmap C6 (G8): blight incursions. Every week, from Ember on, a few camps of the blight appear at
 * the edge of the fog on the newest campaign map. They are made up from the week and the Hearth, so
 * they grow with the village, and they pay iron and embers, so both keep coming after the campaign
 * is over. Each camp can be broken once a week; the next Monday brings new ones.
 *
 * A camp is a [Target] whose id holds everything it is made from: the week, its tier, the Hearth,
 * the map and its spot. So [target] can rebuild it from the id alone, as the battle and the
 * settlement do with the fixed places.
 */
object Incursions {
    const val HEARTH = 3
    const val PER_WEEK = 3
    private const val PREFIX = "blight"

    /** Where a camp may stand: the place whose cloud covers the spot, so a camp only shows where the map is open. */
    data class Edge(val region: String)

    /** The spots at the fog edge of each map, by index; CampaignMap holds where each stands in 3D. */
    val EDGES: Map<Int, List<Edge>> = mapOf(
        1 to listOf("den", "mill", "hill", "abbey", "hill", "abbey", "home", "home", "ford", "mill").map(::Edge),
        2 to listOf("reeds", "farmstead", "chapel", "stilts", "chapel", "stilts", "home", "home", "causeway").map(::Edge),
    )

    private val TIERS = listOf("Blight scouts", "Blight camp", "Blight warband")
    private val BLURBS = listOf(
        "A few blight scouts dug in at the fog edge this week. An easy raid for iron.",
        "The blight raised a camp at the edge of the fog. It is gone by Monday.",
        "A warband of the blight gathers where the fog thins. Hard, and rich in iron and embers.",
    )

    fun weekOf(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** The map the camps come to: the newest one the owner has reached. */
    fun map(s: GameState): Int = Campaign.CAMPAIGNS.keys.filter { Campaign.opened(s, it) }.maxOrNull() ?: 1

    fun isOne(id: String) = id.startsWith("$PREFIX-")

    /** This week's camps, broken ones included; none before [HEARTH]. */
    fun of(s: GameState, day: LocalDate): List<Target> {
        val h = Village.hearth(s)
        if (h < HEARTH) return emptyList()
        val map = map(s)
        val week = weekOf(day)
        val edges = EDGES.getValue(map).withIndex().filter { (_, e) ->
            e.region == "home" || Campaign.target(e.region)?.let { Campaign.open(s, it) } == true
        }.map { it.index }
        val spots = edges.shuffled(Random(week.toEpochDay())).take(PER_WEEK)
        return spots.mapIndexed { tier, spot -> make(week, tier, h, map, spot) }
    }

    /** Whether [t] was broken this week. */
    fun cleared(s: GameState, t: Target): Boolean {
        val (week, tier) = parse(t.id) ?: return false
        return s.blight.week == week && tier in s.blight.cleared
    }

    /** After a raid on a camp: one star or more breaks it for the week. */
    fun settle(s: GameState, id: String, stars: Int): GameState {
        val (week, tier) = parse(id) ?: return s
        if (stars <= 0) return s
        val before = if (s.blight.week == week) s.blight.cleared else emptySet()
        return s.copy(blight = Blight(week, before + tier))
    }

    fun target(id: String): Target? {
        if (!isOne(id)) return null
        val p = id.split("-")
        if (p.size != 6) return null
        val week = p[1].toLongOrNull()?.let(LocalDate::ofEpochDay) ?: return null
        val tier = p[2].toIntOrNull()?.takeIf { it in TIERS.indices } ?: return null
        val h = p[3].toIntOrNull()?.takeIf { it >= 1 } ?: return null
        val map = p[4].toIntOrNull()?.takeIf { it in EDGES } ?: return null
        val spot = p[5].toIntOrNull()?.takeIf { it in EDGES.getValue(map).indices } ?: return null
        return make(week, tier, h, map, spot)
    }

    /** The edge spot a camp stands on, for the map. */
    fun spot(id: String): Pair<Int, Int>? = target(id)?.let { t -> t.campaign to id.split("-")[5].toInt() }

    private fun parse(id: String): Pair<LocalDate, Int>? {
        if (!isOne(id)) return null
        val p = id.split("-")
        val week = p.getOrNull(1)?.toLongOrNull()?.let(LocalDate::ofEpochDay) ?: return null
        val tier = p.getOrNull(2)?.toIntOrNull() ?: return null
        return week to tier
    }

    /** What a camp pays: iron and embers above all, a little food. */
    fun spoils(tier: Int, h: Int) = Stock(food = 25 * h + 15 * tier, iron = 3 * h + 4 * tier + 2, embers = 3 * h + 3 * tier)

    private fun make(week: LocalDate, tier: Int, h: Int, map: Int, spot: Int): Target {
        val r = Random(week.toEpochDay() * 31 + tier * 7 + spot)
        // The weakest camp fights a level under the Hearth, the warband at it.
        val level = (h - 1 + (tier + 1) / 2).coerceIn(1, Village.FOE_MULT.size)
        val hp = { base: Int -> base * (6 + 2 * h) / 5 * (5 + 3 * tier) / 5 }
        val sites = buildList {
            add(Site(if (map == 2) "nest" else "bigtent", 8f, 8f, 2, hp(240), main = true, label = "Blight totem"))
            val ring = listOf(5f to 6f, 11f to 6.5f, 10.5f to 10.5f, 5.5f to 10.5f, 8f to 4.5f, 8f to 11.5f)
            val huts = 2 + tier
            for ((x, z) in ring.shuffled(r).take(huts)) add(Site(if (r.nextBoolean()) "tent" else "hut", x, z, 2, hp(120), label = "Tent"))
            val towers = 1 + tier + h / 3
            val corners = listOf(4.5f to 4.5f, 11.5f to 4.5f, 11.5f to 11.5f, 4.5f to 11.5f)
            for ((x, z) in corners.shuffled(r).take(towers.coerceAtMost(4))) {
                if (h >= 4) add(Site("stonetower", x, z, 1, hp(220), damage = 14 + 4 * h, range = 5.5f, label = "Stone tower"))
                else add(Site("watchtower", x, z, 1, hp(160), damage = 12 + 4 * h, range = 5f, label = "Watchtower"))
            }
        }
        val pool = buildList {
            add(UnitKind.Bandit); add(UnitKind.Bowman)
            if (h <= 3) add(UnitKind.Wolf)
            if (h >= 3) add(UnitKind.Guard)
            if (map == 2) { add(UnitKind.Spider); add(UnitKind.Bats) }
            if (h >= 5 && tier == 2) add(UnitKind.Knight)
        }
        val count = 4 + 2 * h + 4 * tier
        val posts = List(count) {
            val a = r.nextDouble() * Math.PI * 2
            val d = 1.6 + r.nextDouble() * 3.2
            Post(pool[r.nextInt(pool.size)], (8 + Math.cos(a) * d).toFloat(), (8 + Math.sin(a) * d).toFloat(), level)
        }
        val fliers = posts.any { it.kind == UnitKind.Bats }
        return Target(
            id = "$PREFIX-${week.toEpochDay()}-$tier-$h-$map-$spot",
            name = TIERS[tier],
            blurb = BLURBS[tier],
            age = h,
            after = null,
            sites = sites,
            posts = posts,
            spoils = spoils(tier, h),
            mapX = 0f, mapY = 0f,
            advice = if (fliers) "Bats fly over the camp. Bring archers or slingers." else "The totem falls fast once the tents are down. A mixed army does well.",
            mix = if (h >= 3) mapOf(Troop.Warden to 40, Troop.Archer to 30, Troop.Rider to 30) else mapOf(Troop.Warden to 60, Troop.Archer to 40),
            campaign = map,
            ground = Terrain.Blight,
        )
    }
}
