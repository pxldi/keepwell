package app.keepwell.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import app.keepwell.core.Ground
import app.keepwell.core.IsoView
import com.google.android.filament.Engine
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.SceneScope
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberMaterialLoader
import kotlin.math.floor

/** Where the camera looks and how far it is zoomed; the stage owns it while the finger pans. */
class IsoCam(view: IsoView, val minHalf: Float, val maxHalf: Float, val bounds: ClosedFloatingPointRange<Float>) {
    var view by mutableStateOf(view)

    /** The view with the screen's aspect, as the touch layer and the overlays need it. */
    fun fitted(size: IntSize): IsoView = if (size.height == 0) view else view.copy(aspect = size.width.toFloat() / size.height)

    fun ground(p: Offset, size: IntSize): Ground {
        val u = p.x / size.width * 2f - 1f
        val v = 1f - p.y / size.height * 2f
        return fitted(size).groundAt(u, v)
    }

    /** Screen position in pixels of the world point (x, y, z). */
    fun screen(x: Float, y: Float, z: Float, size: IntSize): Offset {
        val (u, v) = fitted(size).screenOf(x, y, z)
        return Offset((u + 1f) / 2f * size.width, (1f - v) / 2f * size.height)
    }

    fun pan(from: Offset, to: Offset, size: IntSize) {
        val a = ground(from, size)
        val b = ground(to, size)
        val tx = (view.targetX + a.x - b.x).coerceIn(bounds)
        val tz = (view.targetZ + a.z - b.z).coerceIn(bounds)
        view = view.copy(targetX = tx, targetZ = tz)
    }

    fun zoom(by: Float) {
        view = view.copy(halfHeight = (view.halfHeight / by).coerceIn(minHalf, maxHalf))
    }
}

@Composable
fun rememberIsoCam(centre: Float = 8f, half: Float = 11f, minHalf: Float = 6f, maxHalf: Float = 22f, reach: Float = 9f): IsoCam =
    remember { IsoCam(IsoView(targetX = centre, targetZ = centre, halfHeight = half), minHalf, maxHalf, (centre - reach)..(centre + reach)) }

/**
 * An isometric scene with a fixed-angle orthographic camera. One finger pans, two pinch,
 * and a tap reports the tile under it. SceneView would take every touch itself, so a transparent
 * layer on top owns them. [overlay] draws over the scene in screen space and gets the size.
 */
@Composable
fun IsoStage(
    engine: Engine,
    modelLoader: ModelLoader,
    cam: IsoCam,
    modifier: Modifier = Modifier,
    continuous: Boolean = false,
    onFrame: ((Long) -> Unit)? = null,
    onTap: ((tileX: Int, tileZ: Int, ground: Ground) -> Unit)? = null,
    overlay: @Composable BoxScope.(IntSize) -> Unit = {},
    content: @Composable SceneScope.() -> Unit,
) {
    val camera = rememberIsoCamera(engine, cam.view)
    val materials = rememberMaterialLoader(engine)
    // Light from the upper left, so the two faces the camera sees differ in shade.
    val sun = rememberMainLightNode(engine) {
        intensity = 120_000f
        lightDirection = Float3(0.45f, -1f, -0.75f)
    }
    var size by remember { mutableStateOf(IntSize.Zero) }
    Box(modifier.fillMaxSize().onSizeChanged { size = it }) {
        SceneView(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            materialLoader = materials,
            surfaceType = SurfaceType.TextureSurface,
            isOpaque = false,
            autoCenterContent = false,
            cameraNode = camera,
            cameraManipulator = null,
            mainLightNode = sun,
            frameRatePolicy = if (continuous) FrameRatePolicy.Continuous() else FrameRatePolicy.OnDemand(),
            onFrame = onFrame,
            content = content,
        )
        Box(
            Modifier.fillMaxSize()
                .pointerInput(cam) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        if (zoom != 1f) cam.zoom(zoom)
                        if (pan != Offset.Zero) cam.pan(centroid - pan, centroid, IntSize(this.size.width, this.size.height))
                    }
                }
                .pointerInput(cam, onTap) {
                    if (onTap != null) detectTapGestures { p ->
                        val g = cam.ground(p, IntSize(this.size.width, this.size.height))
                        onTap(floor(g.x).toInt(), floor(g.z).toInt(), g)
                    }
                },
        )
        overlay(size)
    }
}
