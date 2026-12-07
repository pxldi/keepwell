package app.keepwell.audio

import app.keepwell.core.Battle
import app.keepwell.core.BattleEvent
import app.keepwell.core.Campaign
import app.keepwell.core.Kind
import app.keepwell.core.Side
import app.keepwell.core.Spell
import app.keepwell.core.Troop
import app.keepwell.core.UnitKind
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTest {
    private val sfx = File("src/main/assets/sfx")

    @Test fun everyTrackHasAGain() {
        val used = Music.pools.values.flatten().toSet()
        assertEquals("tracks without a gain, or gains for no track", used, Music.gains.keys)
        for ((track, g) in Music.gains) assertTrue("$track gain $g dB is outside -12..0", g in -12f..0f)
        for (m in Mood.entries) assertTrue("$m has no track", Music.pools[m].orEmpty().isNotEmpty())
    }

    /** With the private music repo checked out, every file there is used and has a gain, and every used track is there. */
    @Test fun theMusicCheckoutMatchesTheTable() {
        val dir = System.getProperty("keepwell.audioDir").orEmpty().takeIf { it.isNotEmpty() }?.let { File(it, "music") } ?: return
        if (!dir.isDirectory) return
        val files = dir.listFiles { f -> f.extension == "ogg" }!!.map { it.nameWithoutExtension }.toSet()
        assertEquals(Music.gains.keys, files)
    }

    @Test fun aBuildWithoutMusicPlaysNothing() {
        for (m in Mood.entries) assertNull(Music.pick(m, emptySet(), 0))
        // A build with only some tracks picks from what it has.
        assertEquals("village_woodland_flute", Music.pick(Mood.Village, setOf("village_woodland_flute"), 3))
    }

    @Test fun theVillagePoolRotates() {
        val all = Music.gains.keys
        val picks = (0 until 4).map { Music.pick(Mood.Village, all, it) }.toSet()
        assertEquals(Music.pools[Mood.Village]!!.toSet(), picks)
    }

    @Test fun focusMusicIsQuieterThanTheVillage() {
        val focus = Music.volume("focus_wandering_clouds", Mood.Focus, 1f)
        val village = Music.volume("village_hearth_and_home", Mood.Village, 1f)
        assertTrue(focus < village / 2)
    }

    @Test fun theCreditsListEveryFile() {
        val credits = File(sfx, "CREDITS.md").readText()
        val rows = credits.lines().filter { it.startsWith("| ") && it.contains(".ogg") }
        val listed = rows.map { it.split("|")[1].trim() }.toSet()
        val files = sfx.listFiles { f -> f.extension == "ogg" }!!.map { it.name }.toSet()
        assertEquals(files, listed)
        for (r in rows) {
            val cells = r.split("|").map { it.trim() }
            // File, title, author, source, licence, effects.
            assertTrue("$r lacks an author or a source", cells[3].isNotEmpty() && cells[4].startsWith("https://"))
            assertEquals("$r: every sound is CC0", "CC0 1.0", cells[5])
            assertTrue("$r does not say which effects it went through", cells[6].isNotEmpty())
        }
    }

    @Test fun everyEffectAndBedHasAFile() {
        for (s in Sfx.entries) assertTrue("${s.path} is missing", File("src/main/assets", s.path).isFile)
        for (a in Ambience.entries) assertTrue("${a.path} is missing", File("src/main/assets", a.path).isFile)
    }

    @Test fun bossesSetTheBattleMusic() {
        fun battle(id: String) = Campaign.target(id)!!.let { Battle(it.sites, it.posts, mapOf(Troop.Warden to 1), emptyMap(), seed = 1, field = Campaign.FIELD) }
        assertEquals(Mood.BlightKing, Cues.battleMood(battle("varn"), defence = false))
        assertEquals(Mood.MireMother, Cues.battleMood(battle("nest"), defence = false))
        assertEquals(Mood.Attack, Cues.battleMood(battle(Campaign.TARGETS.first().id), defence = false))
    }

    @Test fun battleEventsMapToEffects() {
        assertEquals(Sfx.MortarLaunch, Cues.battle(BattleEvent.Shot(0f, 0f, 1f, 1f, 1f, tower = true, mortar = true)))
        assertEquals(Sfx.BowLoose, Cues.battle(BattleEvent.Shot(0f, 0f, 1f, 1f, 1f, tower = true)))
        assertEquals(Sfx.ArrowShot, Cues.battle(BattleEvent.Shot(0f, 0f, 1f, 1f, 1f, tower = false, by = UnitKind.Archer)))
        assertEquals(Sfx.SpellWeb, Cues.battle(BattleEvent.Shot(0f, 0f, 1f, 1f, 1f, tower = false, by = UnitKind.Spider)))
        assertEquals(Sfx.RamWall, Cues.battle(BattleEvent.Blow(0f, 0f, UnitKind.Ram, wall = true)))
        assertEquals(Sfx.ClubHit, Cues.battle(BattleEvent.Blow(0f, 0f, UnitKind.Ram)))
        assertEquals(Sfx.BladeHit, Cues.battle(BattleEvent.Blow(0f, 0f, UnitKind.Knight)))
        assertEquals(Sfx.ClawHit, Cues.battle(BattleEvent.Blow(0f, 0f, UnitKind.Wolf)))
        assertNull(Cues.battle(BattleEvent.Blow(0f, 0f)))
    }

    @Test fun bedsFollowTheMoodAndTheHour() {
        assertEquals(setOf(Ambience.Day, Ambience.Fire), Cues.beds(Mood.Village, 10, forge = false))
        assertEquals(setOf(Ambience.Night, Ambience.Fire, Ambience.Forge), Cues.beds(Mood.Village, 23, forge = true))
        assertEquals(emptySet<Ambience>(), Cues.beds(Mood.Attack, 10, forge = true))
    }

    @Test fun musicSitsUnderTheMeasuredLevel() {
        // A track with no gain at full setting plays at the trim, not at full volume.
        assertEquals(db(Music.TRIM_DB), Music.volume("village_hearth_and_home", Mood.Village, 1f), 1e-4f)
        assertTrue(Music.TRIM_DB < 0f)
    }

    @Test fun theVillageAndTheMapRestBetweenTracksAndBattlesPlayOn() {
        for (turn in 0 until 20) {
            val ms = Music.restMs(Mood.Village, turn)
            assertTrue("rest $ms ms", ms in Music.REST_S.first * 1000L..Music.REST_S.last * 1000L)
            assertTrue(Music.restMs(Mood.Map, turn) > 0L)
        }
        // The gaps vary from one track to the next.
        assertTrue((0 until 5).map { Music.restMs(Mood.Village, it) }.toSet().size > 1)
        for (m in listOf(Mood.Attack, Mood.Defence, Mood.BlightKing, Mood.MireMother, Mood.Focus, Mood.Welcome)) assertEquals(0L, Music.restMs(m, 3))
    }

    @Test fun everyVoicePlaysInTheRateSoundPoolTakes() {
        val voices = Troop.entries.map(Cues::troop) + Kind.entries.map(Cues::select) +
            UnitKind.entries.flatMap { k -> Side.entries.map { Cues.fell(k, it) } } + (1..3).map(Cues::star) + Cues.ATTACK_HORN
        for (v in voices) {
            assertTrue("$v rate", v.rate in 0.5f..2f)
            assertTrue("$v volume", v.volume in 0f..1.5f)
        }
        // Each troop has a sound of its own.
        assertEquals(Troop.entries.size, Troop.entries.map(Cues::troop).toSet().size)
        // Stars climb.
        assertTrue(Cues.star(3).rate > Cues.star(1).rate)
    }

    @Test fun troopsAndBuildingsUseTheirOwnRecordings() {
        assertEquals(Sfx.ShieldBlock, Cues.troop(Troop.Shield).sfx)
        assertEquals(Sfx.SlingThrow, Cues.troop(Troop.Slinger).sfx)
        assertEquals(Sfx.Gallop, Cues.troop(Troop.Rider).sfx)
        assertEquals(Sfx.AxeChop, Cues.select(Kind.Lumber).sfx)
        assertEquals(Sfx.FarmTap, Cues.select(Kind.Farm).sfx)
        assertEquals(Sfx.Wings, Cues.select(Kind.AirPost).sfx)
        assertEquals(Sfx.Wings, Cues.fell(UnitKind.Bats, Side.Defend).sfx)
        assertEquals(Sfx.SlingThrow, Cues.battle(BattleEvent.Shot(0f, 0f, 1f, 1f, 1f, tower = false, by = UnitKind.Slinger)))
        assertEquals("the rally is a horn, as its name says", Sfx.RaidersHorn, Cues.battle(BattleEvent.Cast(Spell.Rally, 0f, 0f)))
    }

    @Test fun buildersHammerOnlyWhileSomethingIsBuilt() {
        assertTrue(Ambience.Build in Cues.beds(Mood.Village, 10, forge = false, building = true))
        assertTrue(Ambience.Build !in Cues.beds(Mood.Village, 10, forge = false, building = false))
        assertTrue(Ambience.Build !in Cues.beds(Mood.Map, 10, forge = false, building = true))
    }

    @Test fun muteSilencesEveryLevel() {
        val s = AudioSettings(music = 10, effects = 10, ambience = 10, muted = true)
        assertEquals(0f, s.music() + s.effects() + s.ambience())
        assertEquals(1f, AudioSettings(music = 10).music())
    }
}
