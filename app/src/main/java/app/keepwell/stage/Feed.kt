package app.keepwell.stage

import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * What Godot should draw. Each screen with a 3D view opens a layer and writes its scene, camera
 * and poses to it; Godot draws the top layer. A layer stays open while its screen is composed, so
 * a battle opened over the village draws the battle and the village comes back when it closes.
 */
object Feed {
    private class Layer(val owner: Any) {
        var scene = EMPTY
        var camera = FloatArray(0)
        var poses = FloatArray(0)
        var fx = FloatArray(0)
    }

    private const val EMPTY = "{}"
    private const val FX_CAP = 100 * Fx.STRIDE
    private val layers = ArrayList<Layer>()
    private var version = 0
    private var shown = 0
    /** When [version] last changed, in nanoseconds, for the log of how long Godot took to show it. */
    private var sent = 0L

    private fun bump() {
        version++
        sent = System.nanoTime()
    }

    @Synchronized fun open(owner: Any) {
        layers += Layer(owner)
        bump()
    }

    @Synchronized fun close(owner: Any) {
        val top = layers.lastOrNull()
        layers.removeAll { it.owner === owner }
        if (top !== layers.lastOrNull()) bump()
    }

    @Synchronized fun scene(owner: Any, json: String) {
        val l = layers.lastOrNull { it.owner === owner } ?: return
        if (l.scene == json) return
        l.scene = json
        if (l === layers.last()) bump()
    }

    @Synchronized fun camera(owner: Any, c: FloatArray) {
        layers.lastOrNull { it.owner === owner }?.camera = c
    }

    @Synchronized fun poses(owner: Any, p: FloatArray) {
        layers.lastOrNull { it.owner === owner }?.poses = p
    }

    /**
     * Queues one-off effects ([Fx]) for Godot to play. Only the top layer's reach it: a screen
     * under another one has nothing on show to play them on, so they are dropped.
     */
    @Synchronized fun fx(owner: Any, f: FloatArray) {
        val l = layers.lastOrNull() ?: return
        if (l.owner !== owner || f.isEmpty()) return
        // A cap, in case Godot stops pulling while it loads; old effects are worth nothing late.
        l.fx = if (l.fx.size + f.size > FX_CAP) f.copyOf() else l.fx + f
    }

    /** The effects queued since Godot last asked, which it plays once. */
    @Synchronized fun takeFx(): FloatArray {
        val l = layers.lastOrNull() ?: return FloatArray(0)
        val out = l.fx
        l.fx = FloatArray(0)
        return out
    }

    @Synchronized fun version(): Int = version

    /** Godot shows scene version [v]. Returns how many ms after it was sent, or -1 when a newer one is already out. */
    @Synchronized fun shown(v: Int): Long {
        shown = v
        return if (v == version) (System.nanoTime() - sent) / 1_000_000 else -1
    }

    /** The owner of the layer Godot draws, or null when none is open. */
    @Synchronized fun top(): Any? = layers.lastOrNull()?.owner

    /** Godot draws the top layer's own scene: it has been sent, and every model of it is loaded. */
    @Synchronized private fun drawn(): Boolean = layers.lastOrNull()?.let { it.scene != EMPTY && shown >= version } ?: true

    /**
     * Waits until Godot draws [owner]'s scene, or [maxMs] passes. A scene whose models are not
     * loaded yet can take seconds on a slow phone, and until then Godot draws the old one.
     */
    suspend fun awaitShown(owner: Any, maxMs: Long = 15000) {
        withTimeoutOrNull(maxMs) { while (top() !== owner || !drawn()) delay(16) }
    }

    /** Waits until Godot draws the scene of a layer other than [from]'s, or [maxMs] passes. */
    suspend fun awaitSwap(from: Any?, maxMs: Long = 15000) {
        withTimeoutOrNull(maxMs) { while (top() === from || !drawn()) delay(16) }
    }

    /** The layers and the version, for a log line. */
    @Synchronized fun describe(): String =
        "version $version, ${layers.size} layers, top scene ${layers.lastOrNull()?.scene?.length ?: 0} chars"

    /** No screen with a 3D view is open. */
    @Synchronized fun isEmpty(): Boolean = layers.isEmpty()

    @Synchronized fun scene(): String = layers.lastOrNull()?.scene ?: EMPTY

    @Synchronized fun camera(): FloatArray = layers.lastOrNull()?.camera ?: FloatArray(0)

    @Synchronized fun poses(): FloatArray = layers.lastOrNull()?.poses ?: FloatArray(0)
}
