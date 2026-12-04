package app.keepwell.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.keepwell.core.IsoView
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.node.CameraNode

/**
 * The camera for [IsoView]. SceneView sets a perspective lens on every viewport change, so this
 * node puts the orthographic projection back each time.
 */
class IsoCamera(engine: Engine) : CameraNode(engine) {
    var iso: IsoView = IsoView()
        set(value) {
            field = value
            pose()
            ortho()
        }

    override fun updateProjection(focalLength: Double, near: Float, far: Float, aspect: Double) = ortho()

    private fun ortho() {
        val vp = viewport
        val aspect = if (vp != null && vp.height > 0) vp.width.toDouble() / vp.height else iso.aspect.toDouble()
        val hh = iso.halfHeight.toDouble()
        val hw = hh * aspect
        camera.setProjection(Camera.Projection.ORTHO, -hw, hw, -hh, hh, 0.5, iso.distance * 3.0)
    }

    private fun pose() {
        val e = iso.eye
        position = Float3(e[0], e[1], e[2])
        lookAt(Float3(iso.targetX, 0f, iso.targetZ), Float3(0f, 1f, 0f), false, 0f)
    }
}

@Composable
fun rememberIsoCamera(engine: Engine, view: IsoView): IsoCamera {
    val cam = remember(engine) { IsoCamera(engine).also { it.iso = view } }
    if (cam.iso != view) cam.iso = view
    return cam
}
