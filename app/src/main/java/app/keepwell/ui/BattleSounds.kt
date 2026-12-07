package app.keepwell.ui

import app.keepwell.audio.Audio
import app.keepwell.audio.Cues
import app.keepwell.audio.Sfx
import app.keepwell.core.BattleEvent

/**
 * What a shot sounds like at each moment of its life. [BattleFx] calls these as the shot leaves,
 * flies and lands on screen, so a sound can be laid on each moment without touching the effects.
 */
internal interface ShotSounds {
    /** The shot leaves the bow, the sling, the crossbow or the mortar. */
    fun launch(shot: BattleEvent.Shot) {}

    /** The shot is in the air for [seconds] of wall time. */
    fun flight(shot: BattleEvent.Shot, seconds: Float) {}

    /** The shot lands where the fight shows it land. */
    fun impact(shot: BattleEvent.Shot) {}

    /** Plays nothing, for tests and screens without sound. */
    object Quiet : ShotSounds
}

/** The battle's shot sounds, from the effects the game ships with. */
internal object BattleSounds : ShotSounds {
    override fun launch(shot: BattleEvent.Shot) {
        Cues.battle(shot)?.let { Audio.play(it) }
    }

    // No sound of a shot in the air yet; a whistle for the mortar's shell would go here.
    override fun flight(shot: BattleEvent.Shot, seconds: Float) {}

    override fun impact(shot: BattleEvent.Shot) {
        when {
            // The shell bursts on the ground: a low, heavy thud under the boom it left with.
            shot.mortar -> Audio.play(Sfx.BlowThud, 1f, 0.6f)
            Cues.battle(shot) == Sfx.ArrowShot -> Audio.play(Sfx.ArrowHit)
        }
    }
}
