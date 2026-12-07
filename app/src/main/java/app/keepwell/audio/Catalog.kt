package app.keepwell.audio

import kotlin.math.pow

/**
 * A sound effect in assets/sfx. [volume] is a trim on top of the level the build script set, and
 * [gapMs] is the shortest time between two starts, so a battle at double speed does not stack a
 * hundred arrows. A [stinger] ducks the music while it plays. A [ui] sound is a tap or a sheet.
 * [voices] is how many of it may sound at once, 0 for no limit (taps and bells). A sound that [varies] plays each time at a slightly
 * different pitch and volume, so a volley does not repeat one recording.
 */
enum class Sfx(
    val file: String,
    val volume: Float = 1f,
    val gapMs: Long = 60,
    val stinger: Boolean = false,
    val ui: Boolean = false,
    val voices: Int = 0,
    val varies: Boolean = false,
) {
    Tap("ui_tap", 0.7f, ui = true),
    SheetOpen("ui_sheet_open", 0.8f, gapMs = 150, ui = true),
    SheetClose("ui_sheet_close", 0.7f, gapMs = 150, ui = true),
    Tab("ui_tab", 0.8f, ui = true),
    Error("ui_error", 0.8f, gapMs = 300, ui = true),
    HabitKept("habit_kept"),
    HabitKeptBody("habit_kept_body", 0.6f),
    HabitTimed("habit_timed", 0.8f),
    Streak("streak", 0.8f),
    Coins("res_coins", 0.8f, gapMs = 200),
    Timber("res_timber", 0.8f, gapMs = 200),
    Stone("res_stone", 0.8f, gapMs = 200),
    BuildPlace("build_place"),
    BuildWork("build_work", 0.8f),
    BuildDone("build_done"),
    HearthRoar("hearth_roar", stinger = true),
    TroopTrained("troop_trained", 0.8f, gapMs = 120),
    TroopDeployed("troop_deployed", 0.8f, gapMs = 90),
    UnitFall("unit_fall", 0.5f, gapMs = 120, voices = 3, varies = true),
    SwordHit("sword_hit", 0.55f, gapMs = 70, voices = 3, varies = true),
    BlowThud("blow_thud", 0.6f, gapMs = 70, voices = 3, varies = true),
    ArrowShot("arrow_shot", 0.5f, gapMs = 60, voices = 3, varies = true),
    ArrowHit("arrow_hit", 0.45f, gapMs = 60, voices = 3, varies = true),
    TowerShot("tower_shot", 0.6f, gapMs = 200, voices = 2, varies = true),
    Mortar("mortar", 0.8f, gapMs = 300, voices = 2, varies = true),
    RamWall("ram_wall", 0.8f, gapMs = 250, voices = 2, varies = true),
    Collapse("collapse", 0.8f, gapMs = 300, voices = 2, varies = true),
    SpellHeal("spell_heal", 0.5f, gapMs = 700),
    SpellWeb("spell_web", 0.5f, gapMs = 300, voices = 2, varies = true),
    RaidersHorn("raiders_horn", 0.8f, gapMs = 2000),
    Victory("victory", stinger = true, gapMs = 2000),
    Defeat("defeat", stinger = true, gapMs = 2000),
    LevelUpBell("levelup_bell", stinger = true, gapMs = 2000),
    TraderBell("trader_bell", 0.8f, gapMs = 1500),
    BellTower("bell_tower", 0.9f, stinger = true, gapMs = 3000),
    Wisps("wisps", 0.8f, gapMs = 1500),
    FocusStart("focus_start", 0.9f, gapMs = 1500),
    FocusEnd("focus_end", 0.9f, gapMs = 1500),
    SlingThrow("sling_throw", 0.5f, gapMs = 90, voices = 3, varies = true),
    ShieldBlock("shield_block", 0.6f, gapMs = 90, voices = 2, varies = true),
    Wings("wings", 0.6f, gapMs = 200),
    Gallop("gallop", 0.7f, gapMs = 200),
    AxeChop("axe_chop", 0.8f, gapMs = 200),
    FarmTap("farm_tap", 0.8f, gapMs = 200),
    WarDrum("war_drum", 0.8f, gapMs = 1500),
    TrapSpike("trap_spike", 0.7f, gapMs = 200, voices = 2, varies = true),
    FireJar("fire_jar", 0.8f, gapMs = 300, voices = 2, varies = true),
    Festival("festival", 0.9f, gapMs = 3000),
    PileCollect("pile_collect", 0.8f, gapMs = 150),

    // Battle moments in layers (tools/audio/build_sfx.py): a launch, a flight, an impact.
    MortarLaunch("mortar_launch", 0.55f, gapMs = 120, voices = 2, varies = true),
    MortarWhistle("mortar_whistle", 0.7f, gapMs = 120, voices = 2, varies = true),
    MortarBoom("mortar_boom", 0.75f, gapMs = 150, voices = 2, varies = true),
    MortarBoom2("mortar_boom_2", 0.75f, gapMs = 150, voices = 2, varies = true),
    BowLoose("bow_loose", 0.5f, gapMs = 50, voices = 4, varies = true),
    ArrowWhoosh("arrow_whoosh", 0.45f, gapMs = 50, voices = 3, varies = true),
    ArrowThunk("arrow_thunk", 0.5f, gapMs = 50, voices = 4, varies = true),
    ArrowSpark("arrow_spark", 0.5f, gapMs = 80, voices = 2, varies = true),
    BoltShot("bolt_shot", 0.6f, gapMs = 150, voices = 2, varies = true),
    BoltHit("bolt_hit", 0.6f, gapMs = 150, voices = 2, varies = true),
    BladeHit("blade_hit", 0.55f, gapMs = 70, voices = 3, varies = true),
    ClubHit("club_hit", 0.6f, gapMs = 70, voices = 3, varies = true),
    ClawHit("claw_hit", 0.55f, gapMs = 70, voices = 3, varies = true),
    UnitFall2("unit_fall_2", 0.5f, gapMs = 120, voices = 3, varies = true),
    UnitFallHeavy("unit_fall_heavy", 0.6f, gapMs = 200, voices = 2, varies = true),
    CollapseBig("collapse_big", 0.7f, gapMs = 300, voices = 2, varies = true),
    ;

    val path: String get() = "sfx/$file.ogg"
}

/** A looping bed of sound under the music, in assets/sfx. */
enum class Ambience(val file: String, val volume: Float) {
    Day("amb_day", 0.8f),
    Night("amb_night", 0.7f),
    Wind("amb_wind", 0.6f),
    Forge("amb_forge", 0.5f),
    Fire("amb_fire", 0.8f),
    /** Hammering now and then while builders are at work. */
    Build("amb_build", 0.7f),
    ;

    val path: String get() = "sfx/$file.ogg"
}

/** What the music is for. Each mood has a pool of tracks; a pool of more than one rotates. */
enum class Mood(val offsetDb: Float = 0f, val rests: Boolean = false) {
    Welcome,
    /** The village and the map rest between tracks: the owner spends a long time there, and the beds carry the quiet. */
    Village(rests = true),
    /** Focus music sits well under the rest, so it does not pull the owner out of the work. */
    Focus(-8f),
    Map(rests = true),
    Attack,
    Defence,
    BlightKing,
    MireMother,
}

/**
 * The music: licensed ELV Games tracks from the private keepwell-audio repo, copied into
 * assets/music at build time (keepwell.audioDir). A build without them has no music and plays on
 * silently.
 */
object Music {
    val pools: Map<Mood, List<String>> = mapOf(
        Mood.Welcome to listOf("welcome_hearth_fire"),
        Mood.Village to listOf("village_long_way_home", "village_woodland_flute", "village_hearth_and_home", "village_tale_of_the_wanderer"),
        Mood.Focus to listOf("focus_wandering_clouds"),
        Mood.Map to listOf("map_tale_as_old_as_time"),
        Mood.Attack to listOf("attack_knights_valor"),
        Mood.Defence to listOf("defence_hearts_under_siege"),
        Mood.BlightKing to listOf("boss_heros_last_stance"),
        Mood.MireMother to listOf("boss_titan_clash"),
    )

    /**
     * Gain in dB per track that brings it to about -16 LUFS integrated with its true peak at or
     * under -1 dBTP, measured with ffmpeg's ebur128 filter. A player cannot boost, so a track
     * already under -16 LUFS gets 0 and stays a little quiet.
     */
    val gains: Map<String, Float> = mapOf(
        // name to gain        // integrated LUFS, true peak dBTP as shipped
        "welcome_hearth_fire" to -2.1f, // -13.9, -1.0
        "village_long_way_home" to -3.1f, // -12.9, -0.5
        "village_woodland_flute" to -1.8f, // -14.2, -1.0
        "village_hearth_and_home" to 0.0f, // -16.2, -1.0
        "village_tale_of_the_wanderer" to -2.1f, // -13.9, -1.1
        "focus_wandering_clouds" to -0.5f, // -15.5, -1.0
        "map_tale_as_old_as_time" to -1.2f, // -14.8, -1.1
        "attack_knights_valor" to -5.8f, // -10.2, -0.3
        "defence_hearts_under_siege" to -4.7f, // -11.3, -0.8
        "boss_heros_last_stance" to -3.7f, // -12.3, -0.8
        "boss_titan_clash" to -2.0f, // -14.0, -1.0
    )

    fun path(track: String) = "music/$track.ogg"

    /** All music sits this far under the measured level: at -16 LUFS it covered the effects and the beds. */
    const val TRIM_DB = -4f

    /** The shortest and longest rest in seconds between two tracks of a mood that [Mood.rests]. */
    val REST_S = 75..150

    /** The rest before the next track of [mood] after [turn] earlier starts, in milliseconds; 0 for a mood that plays on. */
    fun restMs(mood: Mood, turn: Int): Long {
        if (!mood.rests) return 0L
        // A spread from the turn, so the gaps vary but a test can name them.
        val span = REST_S.last - REST_S.first
        return (REST_S.first + Math.floorMod(turn * 37, span + 1)) * 1000L
    }

    /** The next track for [mood] after [turn] earlier starts, from the tracks this build has; null plays nothing. */
    fun pick(mood: Mood, available: Set<String>, turn: Int): String? {
        val pool = pools[mood].orEmpty().filter { it in available }
        return if (pool.isEmpty()) null else pool[Math.floorMod(turn, pool.size)]
    }

    /** The player volume for [track] in [mood] at a music setting of [setting]. */
    fun volume(track: String, mood: Mood, setting: Float): Float =
        (setting * db((gains[track] ?: 0f) + mood.offsetDb + TRIM_DB)).coerceIn(0f, 1f)
}

/** An effect played at a [rate] (pitch and speed, 0.5 to 2) and a [volume], so one recording can voice several things. */
data class Voice(val sfx: Sfx, val rate: Float = 1f, val volume: Float = 1f)

/** Decibels to a linear amplitude. */
fun db(d: Float): Float = 10f.pow(d / 20f)
