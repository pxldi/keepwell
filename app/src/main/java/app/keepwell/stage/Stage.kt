package app.keepwell.stage

import org.godotengine.godot.Godot
import org.godotengine.godot.GodotFragment
import org.godotengine.godot.plugin.GodotPlugin

/**
 * The embedded Godot engine that draws the 3D scenes. It sits behind the Compose UI for the
 * life of the activity, because Godot runs once per process and cannot be started again.
 */
class Stage : GodotFragment() {
    override fun getCommandLine(): MutableList<String> =
        (super.getCommandLine() + listOf("--main-pack", "res://keepwell.pck")).toMutableList()

    override fun getHostPlugins(godot: Godot): Set<GodotPlugin> = super.getHostPlugins(godot) + Bridge(godot)

    companion object {
        /** Godot has drawn a scene since the process started. */
        @Volatile var drawn = false
    }
}
