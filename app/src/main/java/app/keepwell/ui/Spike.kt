package app.keepwell.ui

import android.util.Log
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import app.keepwell.core.IsoView
import com.google.android.filament.Engine
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelInstance
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Spike(engine: Engine, modelLoader: ModelLoader) {
    val iso = remember { IsoView(halfHeight = 7f) }
    val cam = rememberIsoCamera(engine, iso)
    val materials = rememberMaterialLoader(engine)
    val units = remember { arrayOfNulls<ModelNode>(40) }
    var tapped by remember { mutableStateOf("tap a tile") }
    var frames by remember { mutableStateOf(0) }
    var t0 by remember { mutableStateOf(0L) }
    Box(Modifier.fillMaxSize()) {
        SceneView(
            modifier = Modifier.fillMaxSize().pixelated(),
            engine = engine,
            modelLoader = modelLoader,
            materialLoader = materials,
            surfaceType = SurfaceType.TextureSurface,
            isOpaque = false,
            autoCenterContent = false,
            cameraNode = cam,
            cameraManipulator = null,
            frameRatePolicy = FrameRatePolicy.Continuous(),
            onFrame = { nanos ->
                val t = nanos / 1e9f
                if (t0 == 0L) t0 = nanos
                frames++
                if (frames % 120 == 0) Log.i("Spike", "fps ${frames / ((nanos - t0) / 1e9f)}")
                units.forEachIndexed { i, n ->
                    n ?: return@forEachIndexed
                    val r = 1.5f + (i % 5)
                    val a = t * 0.4f + i
                    n.position = Float3(cos(a) * r, 0.1f, sin(a) * r)
                }
            },
        ) {
            for (x in -8..7) for (z in -8..7) {
                val c = if ((x + z) % 2 == 0) 0xFF4F8F2F.toInt() else 0xFF5FA03A.toInt()
                CubeNode(
                    size = Float3(1f, 0.2f, 1f),
                    materialInstance = remember(c) { materials.createColorInstance(c, 0f, 1f, 0f) },
                    position = Float3(x + 0.5f, -0.1f, z + 0.5f),
                )
            }
            rememberModelInstance(modelLoader, "models/stone.glb")?.let { ModelNode(modelInstance = it, position = Float3(0.5f, 0f, 0.5f), scale = Float3(3f)) }
            for (i in 0 until 40) {
                rememberModelInstance(modelLoader, "models/isopod.glb")?.let {
                    ModelNode(modelInstance = it, autoAnimate = false, scale = Float3(2.5f), apply = { units[i] = this })
                }
            }
        }
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures { p ->
                val u = p.x / size.width * 2f - 1f
                val v = 1f - p.y / size.height * 2f
                val g = iso.copy(aspect = size.width.toFloat() / size.height).groundAt(u, v)
                tapped = "tile ${kotlin.math.floor(g.x).toInt()}, ${kotlin.math.floor(g.z).toInt()}"
                Log.i("Spike", tapped)
            }
        })
        Text(tapped, color = Color.White)
    }
}
