package app.keepwell.stage

import org.godotengine.godot.GodotFragment

/**
 * The embedded Godot engine that draws the 3D scenes. It sits behind the Compose UI for the
 * life of the activity, because Godot runs once per process and cannot be started again.
 */
class Stage : GodotFragment() {
    override fun getCommandLine(): MutableList<String> =
        (super.getCommandLine() + listOf("--main-pack", "res://keepwell.pck")).toMutableList()
}
