package app.keepwell.ui

import io.github.sceneview.node.ModelNode
import java.util.WeakHashMap

/**
 * A unit model's own clips (Idle, Walk, Attack), posed from the game's clock. SceneView could
 * play them itself, but the battle needs the swing to land on the tick the blow is dealt.
 */
class Clips(node: ModelNode) {
    private val animator = node.animator
    private val index = (0 until animator.animationCount).associateBy { animator.getAnimationName(it) }

    val animated get() = "Walk" in index

    fun duration(name: String): Float = index[name]?.let { animator.getAnimationDuration(it) } ?: 1f

    /** Shows clip [name] at [time] seconds, looping. */
    fun pose(name: String, time: Float) {
        val i = index[name] ?: index["Idle"] ?: return
        val d = animator.getAnimationDuration(i)
        animator.applyAnimation(i, if (d > 0f) ((time % d) + d) % d else 0f)
        animator.updateBoneMatrices()
    }

    /**
     * Loops Attack once per [cooldown], with the clip's strike frame at the moment of the blow.
     * [sinceBlow] runs from 0 at a blow to [cooldown] at the next.
     */
    fun attack(sinceBlow: Float, cooldown: Float) {
        val d = duration("Attack")
        val phase = (sinceBlow / cooldown + STRIKE) % 1f
        pose("Attack", phase * d)
    }

    private companion object {
        /** Where in the Attack clip the weapon lands, as a fraction of its length. */
        const val STRIKE = 0.55f
    }
}

private val cache = WeakHashMap<ModelNode, Clips>()

val ModelNode.clips: Clips get() = cache.getOrPut(this) { Clips(this) }
