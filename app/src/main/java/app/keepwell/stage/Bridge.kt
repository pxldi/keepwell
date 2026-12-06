package app.keepwell.stage

import android.os.Process
import android.os.SystemClock
import android.util.Log
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.UsedByGodot

/**
 * The Keepwell singleton the Godot scene sees. Godot pulls the scene, the camera and the poses
 * from [Feed] on its own thread once a frame, so the latest of each wins and nothing queues up
 * while the app is busy. The one-off effects ([fx]) queue
 * instead, so each plays once. The calls the other way are [shown] and [firstFrame].
 */
class Bridge(godot: Godot) : GodotPlugin(godot) {
    override fun getPluginName() = "Keepwell"

    @UsedByGodot fun sceneVersion(): Int = Feed.version()

    @UsedByGodot fun scene(): String = Feed.scene()

    @UsedByGodot fun camera(): FloatArray = Feed.camera()

    @UsedByGodot fun poses(): FloatArray = Feed.poses()

    /** One-off effects to play ([Fx]), each handed over once. */
    @UsedByGodot fun fx(): FloatArray = Feed.takeFx()

    /** Godot has put up the scene of version [v], every model of it loaded. */
    @UsedByGodot fun shown(v: Int) {
        val ms = Feed.shown(v)
        // How long a swap took, as the map after a battle: `adb logcat -s Keepwell godot` adds Godot's own split.
        if (ms >= 0) Log.i("Keepwell", "scene $v shown $ms ms after it was sent")
    }

    /** Logs a step of the engine's start, for the time to first frame. */
    @UsedByGodot fun mark(step: String) {
        Log.i("Keepwell", "mark $step ${SystemClock.uptimeMillis() - Process.getStartUptimeMillis()} ms")
    }

    /**
     * A debug build's Godot found that what it draws differs from the scene it was sent. Logged
     * with the layers, so a scene that went missing can be traced from `adb logcat -s Keepwell`.
     */
    @UsedByGodot fun problem(text: String) {
        Log.e("Keepwell", "scene check failed: $text; feed ${Feed.describe()}")
    }

    /** Godot has drawn the first frame with a scene in it, so the splash can go. */
    @UsedByGodot fun firstFrame() {
        Stage.drawn = true
        Log.i("Keepwell", "first frame ${SystemClock.uptimeMillis() - Process.getStartUptimeMillis()} ms after process start")
    }
}
