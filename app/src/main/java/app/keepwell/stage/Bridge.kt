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
 * while the app is busy. No call goes the other way except [firstFrame].
 */
class Bridge(godot: Godot) : GodotPlugin(godot) {
    override fun getPluginName() = "Keepwell"

    @UsedByGodot fun sceneVersion(): Int = Feed.version()

    @UsedByGodot fun scene(): String = Feed.scene()

    @UsedByGodot fun camera(): FloatArray = Feed.camera()

    @UsedByGodot fun poses(): FloatArray = Feed.poses()

    /** Godot has drawn the first frame with a scene in it. */
    @UsedByGodot fun firstFrame() {
        Log.i("Keepwell", "first frame ${SystemClock.uptimeMillis() - Process.getStartUptimeMillis()} ms after process start")
    }
}
