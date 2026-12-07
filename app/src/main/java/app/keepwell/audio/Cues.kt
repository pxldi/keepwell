package app.keepwell.audio

import app.keepwell.core.Battle
import app.keepwell.core.BattleEvent
import app.keepwell.core.Feast
import app.keepwell.core.Kind
import app.keepwell.core.Res
import app.keepwell.core.Side
import app.keepwell.core.Spell
import app.keepwell.core.TrapKind
import app.keepwell.core.Troop
import app.keepwell.core.UnitKind

/** Which music, beds and effects fit what the game shows. Pure, so the choices are tested on the JVM. */
object Cues {
    /** A boss on the field sets the music; otherwise the side the owner is on does. */
    fun battleMood(b: Battle, defence: Boolean): Mood = when {
        b.fighters.any { it.kind == UnitKind.BlightKing } -> Mood.BlightKing
        b.fighters.any { it.kind == UnitKind.MireMother } -> Mood.MireMother
        defence -> Mood.Defence
        else -> Mood.Attack
    }

    /**
     * The beds under [mood] at [hour]: birds by day and crickets from 21:00, the Hearth's fire, the
     * forge and, while anything is [building], the builders' hammers in the village.
     */
    fun beds(mood: Mood?, hour: Int, forge: Boolean, building: Boolean = false): Set<Ambience> {
        val day = if (hour in 6..20) Ambience.Day else Ambience.Night
        return when (mood) {
            Mood.Village, Mood.Welcome -> setOfNotNull(day, Ambience.Fire, Ambience.Forge.takeIf { forge }, Ambience.Build.takeIf { building })
            Mood.Map -> setOf(Ambience.Wind)
            else -> emptySet()
        }
    }

    /**
     * The first sound of one battle event, or null for one that stays quiet. For a shot it is the
     * launch; BattleSfx adds the flight and the impact.
     */
    fun battle(e: BattleEvent): Sfx? = when (e) {
        is BattleEvent.Shot -> when {
            e.mortar -> Sfx.MortarLaunch
            e.tower -> Sfx.BowLoose
            (e.by?.web ?: 0f) > 0f -> Sfx.SpellWeb
            e.by == UnitKind.Slinger || e.by == UnitKind.Bowman || e.by == UnitKind.Hurler -> Sfx.SlingThrow
            else -> Sfx.ArrowShot
        }
        is BattleEvent.Blow -> when (val k = e.by) {
            // A mortar's landing: the shot already boomed.
            null -> null
            else -> if (e.wall && k.rams) Sfx.RamWall else if (k in BLADES) Sfx.BladeHit else if (k in BattleSfx.CLAWS) Sfx.ClawHit else Sfx.ClubHit
        }
        is BattleEvent.Heal -> Sfx.SpellHeal
        is BattleEvent.Fell -> Sfx.UnitFall
        is BattleEvent.Razed -> Sfx.CollapseBig
        is BattleEvent.Rallied -> Sfx.SpellHeal
        is BattleEvent.Sprung -> if (e.kind == TrapKind.Spike) Sfx.TrapSpike else Sfx.FireJar
        is BattleEvent.Cast -> when (e.spell) {
            Spell.Rally -> Sfx.RaidersHorn
            Spell.Burst -> Sfx.MortarBoom
            Spell.Lift -> Sfx.Wisps
        }
    }

    /**
     * How a fallen fighter sounds: the owner's constructs crumble a little higher than raiders, big
     * ones low and heavy, fliers flap off, and a boss comes down like a building.
     */
    fun fell(kind: UnitKind, side: Side): Voice = when {
        kind == UnitKind.BlightKing || kind == UnitKind.MireMother -> Voice(Sfx.CollapseBig, 0.8f)
        kind in HEAVY -> Voice(Sfx.UnitFallHeavy)
        kind == UnitKind.Wisp -> Voice(Sfx.Wisps, 1.4f, 0.5f)
        kind.flies -> Voice(Sfx.Wings, 1.3f, 0.7f)
        kind == UnitKind.Spiderling -> Voice(Sfx.UnitFall, 1.5f, 0.6f)
        side == Side.Attack -> Voice(Sfx.UnitFall, 1.15f)
        else -> Voice(Sfx.UnitFall)
    }

    private val HEAVY = setOf(UnitKind.Rider, UnitKind.Knight, UnitKind.Ram)

    /** The troop's own sound when it is trained or sent onto the field. */
    fun troop(t: Troop): Voice = when (t) {
        Troop.Warden -> Voice(Sfx.BlowThud, 0.8f, 0.8f)
        Troop.Archer -> Voice(Sfx.ArrowShot, 1.2f, 0.7f)
        Troop.Shield -> Voice(Sfx.ShieldBlock)
        Troop.Slinger -> Voice(Sfx.SlingThrow, 1f, 0.8f)
        Troop.Rider -> Voice(Sfx.Gallop, 0.85f)
        Troop.Wisp -> Voice(Sfx.Wisps, 1.25f, 0.6f)
        Troop.Ram -> Voice(Sfx.RamWall, 1.3f, 0.6f)
    }

    /**
     * The knock a building gives when the owner taps it: wood for most, and the sound of its work
     * where it has one, kept short and quiet so tapping around the village never gets loud.
     */
    fun select(kind: Kind): Voice = when (kind) {
        Kind.Hall -> Voice(Sfx.HearthRoar, 1.3f, 0.35f)
        Kind.Camp, Kind.Barracks, Kind.Stoneworks -> Voice(Sfx.TroopTrained, 0.9f, 0.6f)
        Kind.Loft -> Voice(Sfx.Wisps, 1.1f, 0.45f)
        Kind.Granary -> Voice(Sfx.FarmTap, 0.9f, 0.5f)
        Kind.TimberYard -> Voice(Sfx.AxeChop, 0.85f, 0.45f)
        Kind.EmberChest -> Voice(Sfx.Coins, 1.1f, 0.4f)
        Kind.Tower -> Voice(Sfx.TowerShot, 1.1f, 0.4f)
        Kind.Mortar -> Voice(Sfx.BlowThud, 0.6f, 0.7f)
        Kind.AirPost -> Voice(Sfx.Wings, 0.9f, 0.5f)
        Kind.PatrolPost -> Voice(Sfx.TroopTrained, 1.1f, 0.5f)
        Kind.Forge -> Voice(Sfx.BuildWork, 1.2f, 0.4f)
        Kind.Lumber -> Voice(Sfx.AxeChop, 1f, 0.5f)
        Kind.Farm -> Voice(Sfx.FarmTap, 1f, 0.5f)
        Kind.Watermill -> Voice(Sfx.Coins, 1.2f, 0.35f)
        Kind.BellTower -> Voice(Sfx.TraderBell, 0.8f, 0.45f)
        Kind.Scriptorium -> Voice(Sfx.Tab, 0.9f)
        Kind.StandingStone -> Voice(Sfx.Wisps, 0.8f, 0.5f)
        else -> Voice(Sfx.Tap, 0.75f)
    }

    /** The owner's horn when an attack starts: the raiders' horn, higher and brighter. */
    val ATTACK_HORN = Voice(Sfx.RaidersHorn, 1.26f, 0.8f)

    /** A star won in a battle: the chime climbs with each one. */
    fun star(n: Int): Voice = Voice(Sfx.Streak, 0.9f + 0.15f * n.coerceIn(1, 3), 0.9f)

    /** Fighters that strike with an edge; the rest hit with clay, stone, claws or fists. */
    val BLADES = setOf(UnitKind.Bandit, UnitKind.Knight, UnitKind.BlightKing)

    /** The sound of a resource coming in. */
    /** The village event a whole routine sets off. */
    fun feast(f: Feast): Voice = when (f) {
        Feast.Bell -> Voice(Sfx.BellTower)
        Feast.Market -> Voice(Sfx.TraderBell)
        Feast.Fire -> Voice(Sfx.HearthRoar, 0.9f)
    }

    fun income(r: Res): Sfx = when (r) {
        Res.Timber -> Sfx.Timber
        else -> Sfx.Coins
    }
}
