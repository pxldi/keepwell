package app.keepwell.stage

import android.content.res.Resources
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

    /** This frame's shapes on the battlefield ([Marks]). */
    @UsedByGodot fun marks(): FloatArray = Feed.marks()

    /** How much the marks and the pins show, from 0 to 1. */
    @UsedByGodot fun shade(): Float = Feed.shade()

    /** The app's own chips and plaques in the world ([Pin]); [pins] is worth reading again once this moves on. */
    @UsedByGodot fun pinsVersion(): Int = Feed.pinsVersion()

    @UsedByGodot fun pins(): FloatArray = Feed.pins()

    /** Pixels to a dp. */
    @UsedByGodot fun density(): Float = Resources.getSystem().displayMetrics.density

    /** The RGBA pixels of pin [id], asked for once per picture. */
    @UsedByGodot fun picture(id: Int): ByteArray = Feed.picture(id)

    /** A finger is on the scene ([Feed.touched]). */
    @UsedByGodot fun touched(): Boolean = Feed.touched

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
