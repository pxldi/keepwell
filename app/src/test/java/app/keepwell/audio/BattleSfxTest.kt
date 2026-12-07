package app.keepwell.audio

import app.keepwell.core.Battle
import app.keepwell.core.BattleEvent
import app.keepwell.core.IsoView
import app.keepwell.core.Post
import app.keepwell.core.Site
import app.keepwell.core.UnitKind
import app.keepwell.ui.BattleFx
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleSfxTest {
    private val tower = Site("tower", 2f, 2f, 1, 100, damage = 5)
    private val mortar = Site("mortar", 6f, 2f, 2, 100, damage = 5, splash = 1.5f)
    private val airPost = Site("air", 10f, 2f, 1, 100, damage = 5, airOnly = true)
    private val hall = Site("hall", 2f, 10f, 3, 300, main = true)
    private val battle = Battle(listOf(tower, mortar, airPost, hall), listOf(Post(UnitKind.Shield, 5f, 5f), Post(UnitKind.Knight, 8f, 8f)))

    private class Played(val voice: Voice, val x: Float, val z: Float, val at: Float)

    /** Steps the sounds in small steps from [from] to [to] and returns what played, with when. */
    private fun run(events: List<BattleEvent>, from: Float = 0f, to: Float = 3f): List<Played> {
        val out = ArrayList<Played>()
        var now = from
        val s = BattleSfx(battle, Random(7), landsAt = { from }) { v, x, z -> out += Played(v, x, z, now) }
        s.heard(events, from)
        while (now <= to) { s.frame(now); now += 0.01f }
        return out
    }

    @Test fun aMortarShotIsAThumpAWhistleAndABoomOnTheBattleClock() {
        val shot = BattleEvent.Shot(6f, 2f, 1.6f, 9f, 9f, tower = true, mortar = true)
        val played = run(listOf(shot), from = 1f)
        val sfx = played.map { it.voice.sfx }
        assertEquals(Sfx.MortarLaunch, sfx[0])
        assertEquals(Sfx.MortarWhistle, sfx[1])
        assertTrue(sfx[2] == Sfx.MortarBoom || sfx[2] == Sfx.MortarBoom2)
        assertEquals(1f, played[0].at, 0.011f)
        // The boom lands with the hit on screen, and both it and the whistle are heard where the shell falls.
        assertEquals(1f + BattleFx.FLIGHT, played[2].at, 0.011f)
        assertEquals(9f, played[2].x)
        assertTrue(played[1].at > played[0].at && played[1].at < played[2].at)
        // The whistle is sped up to end close to the boom, never more than a few frames after it.
        val whistleEnds = played[1].at + BattleSfx.WHISTLE_S / played[1].voice.rate
        assertTrue("whistle ends at $whistleEnds", whistleEnds <= played[2].at + 0.06f)
    }

    @Test fun aShotFliesAsLongAsTheSceneShowsIt() {
        assertEquals(BattleFx.FLIGHT, BattleSfx.FLIGHT)
        // A longer arc for the shell moves its boom and its whistle with it.
        val out = ArrayList<Pair<Sfx, Float>>()
        var now = 0f
        val s = BattleSfx(battle, Random(2), airtime = { if (it.mortar) 1.2f else BattleFx.FLIGHT }) { v, _, _ -> out += v.sfx to now }
        s.heard(listOf(BattleEvent.Shot(6f, 2f, 1.6f, 9f, 9f, tower = true, mortar = true)), 0f)
        while (now <= 2f) { s.frame(now); now += 0.01f }
        assertEquals(1.2f, out.last().second, 0.011f)
        assertEquals(1.2f - BattleSfx.WHISTLE_S, out.first { it.first == Sfx.MortarWhistle }.second, 0.011f)
    }

    @Test fun nothingPlaysBeforeItsMoment() {
        val out = ArrayList<Voice>()
        val s = BattleSfx(battle, Random(1)) { v, _, _ -> out += v }
        s.heard(listOf(BattleEvent.Shot(2f, 2f, 1.6f, 5f, 5f, tower = true)), 4f)
        s.frame(4f)
        assertEquals(listOf(Sfx.BowLoose), out.map { it.sfx })
        s.frame(4f + BattleFx.FLIGHT / 2)
        assertEquals(Sfx.ArrowWhoosh, out.last().sfx)
        assertEquals(1, s.waiting)
        s.frame(4f + BattleFx.FLIGHT)
        assertEquals(0, s.waiting)
    }

    @Test fun anArrowSparksOffArmourAndThunksIntoTheRest() {
        // The shield-bearer stands at (5, 5), the champion at (8, 8).
        assertEquals(Sfx.ArrowSpark, run(listOf(BattleEvent.Shot(2f, 2f, 1.6f, 8f, 8f, tower = true))).last().voice.sfx)
        assertEquals(Sfx.ArrowThunk, run(listOf(BattleEvent.Shot(2f, 2f, 1.6f, 12f, 12f, tower = true))).last().voice.sfx)
    }

    @Test fun theAirPostThrowsBolts() {
        val played = run(listOf(BattleEvent.Shot(10f, 2f, 1.6f, 12f, 12f, tower = true))).map { it.voice.sfx }
        assertEquals(listOf(Sfx.BoltShot, Sfx.ArrowWhoosh, Sfx.BoltHit), played)
    }

    @Test fun blowsSoundLikeWhatStrikes() {
        fun blow(k: UnitKind?, x: Float = 20f, wall: Boolean = false) = run(listOf(BattleEvent.Blow(x, x, k, wall))).map { it.voice.sfx }
        assertTrue(blow(UnitKind.Bandit).single() in setOf(Sfx.BladeHit, Sfx.SwordHit))
        assertEquals(listOf(Sfx.ClawHit), blow(UnitKind.Wolf))
        assertTrue(blow(UnitKind.Warden).single() in setOf(Sfx.ClubHit, Sfx.BlowThud))
        assertEquals(listOf(Sfx.RamWall), blow(UnitKind.Ram, wall = true))
        // A blow on the shield-bearer is taken on the shield.
        assertEquals(listOf(Sfx.ShieldBlock), blow(UnitKind.Bandit, x = 5.2f))
        // A shell's landing has no blow of its own; the impact booms.
        assertEquals(emptyList<Sfx>(), blow(null))
    }

    @Test fun theHallComesDownWithACrash() {
        assertEquals(Sfx.CollapseBig, run(listOf(BattleEvent.Razed(3))).single().voice.sfx)
        assertEquals(Sfx.Collapse, run(listOf(BattleEvent.Razed(0))).single().voice.sfx)
    }

    @Test fun aFallIsHeardAsTheBodyLands() {
        val knight = battle.fighters.first { it.kind == UnitKind.Knight }
        val played = run(listOf(BattleEvent.Fell(knight.id, knight.side)), from = 2f)
        assertEquals(Sfx.UnitFallHeavy, played.single().voice.sfx)
        assertEquals(2f + BattleSfx.LAND_S, played.single().at, 0.011f)
    }

    @Test fun volleysVaryByAFewPercent() {
        val r = Random(3)
        val takes = (0 until 200).map { vary(Sfx.BowLoose, r) }
        assertTrue(takes.all { (rate, vol) -> rate in (1f - VARY_RATE)..(1f + VARY_RATE) && vol in (1f - VARY_VOLUME)..1f })
        assertTrue("the pitch spreads", takes.maxOf { it.first } - takes.minOf { it.first } > VARY_RATE)
        // A tap or a stinger always sounds the same.
        assertEquals(1f to 1f, vary(Sfx.Tap, r))
        assertEquals(1f to 1f, vary(Sfx.Victory, r))
        for (s in Sfx.entries) if (s.ui || s.stinger) assertTrue("$s varies", !s.varies)
    }

    @Test fun onlySoManyOfOneSoundPlayAtOnceAndTheLoudestWin() {
        val p = Polyphony()
        val s = Sfx.MortarBoom
        for (i in 1..s.voices) {
            assertEquals(Polyphony.PLAY, p.admit(s, 0.5f, 0L))
            p.started(s, i, 0.2f * i, 0L, 1000L)
        }
        // Full: a quieter start is dropped, a louder one takes the quietest voice's place.
        assertEquals(Polyphony.SKIP, p.admit(s, 0.1f, 10L))
        assertEquals(1, p.admit(s, 0.9f, 10L))
        // Once a sound has played out, its voice is free again.
        assertEquals(Polyphony.PLAY, p.admit(s, 0.1f, 1001L))
        for (x in Sfx.entries) if (x.varies) assertTrue("$x voices", x.voices in 1..8)
        // Taps, bells and stingers have no cap: a fifth tap in a row plays like the first.
        for (i in 1..5) {
            assertEquals(Polyphony.PLAY, p.admit(Sfx.Tap, 0.5f, 20L))
            p.started(Sfx.Tap, 100 + i, 0.5f, 20L, 1500L)
        }
        for (x in Sfx.entries) if (x.ui || x.stinger) assertEquals("$x is capped", 0, x.voices)
    }

    @Test fun theEarHearsTheMiddleOfTheScreenBest() {
        val view = IsoView(targetX = 10f, targetZ = 10f, halfHeight = Ear.NEAR_HALF)
        val centre = Ear.hear(view, 10f, 10f)
        assertEquals(1f, centre.gain, 1e-4f)
        assertEquals(0f, centre.pan, 1e-4f)
        val far = Ear.hear(view, 60f, 60f)
        assertTrue(far.gain < centre.gain && far.gain >= Ear.FLOOR * Ear.MIN_ZOOM)
        // Zoomed out, the same spot is a little further off.
        assertTrue(Ear.hear(view.copy(halfHeight = 24f), 10f, 10f).gain < centre.gain)
        // A sound right of the middle leans right.
        val (u, _) = view.screenOf(14f, 0f, 6f)
        val side = Ear.hear(view, 14f, 6f)
        assertTrue(u * side.pan > 0f)
        assertTrue(side.left(1f) != side.right(1f))
    }
}
