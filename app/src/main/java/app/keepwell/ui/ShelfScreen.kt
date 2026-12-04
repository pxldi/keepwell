package app.keepwell.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.google.android.filament.Engine
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberModelInstance

private data class Vessel(val area: String, val kind: String, val unlock: Int?)

private val vessels = listOf(
    Vessel("Body", "Jar", null),
    Vessel("Mind", "Carboy", 600),
    Vessel("Work", "Tank", 1200),
)

/** The glasshouse: every vessel at once, joined by tubes. Only the jar is alive in the prototype. */
@Composable
fun ShelfScreen(engine: Engine, modelLoader: ModelLoader, onOpenJar: () -> Unit, insets: PaddingValues, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
    World {
        GlasshouseScene(engine, modelLoader, Modifier.fillMaxSize().pixelated().padding(top = insets.calculateTopPadding() + 60.dp, bottom = insets.calculateBottomPadding() + 40.dp))
    }
    Column(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding())) {
        Column(Modifier.padding(start = 24.dp, top = 14.dp, end = 24.dp)) {
            Text("Glasshouse", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
            Text("One vessel per area of life. Tubes let companions visit.", style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            vessels.forEach { v ->
                val open = v.unlock == null
                Column(
                    Modifier.weight(1f)
                        .alpha(if (open) 1f else 0.7f).pane(RoundedCornerShape(18.dp))
                        .clickable(enabled = open, role = Role.Button, onClickLabel = "Open the ${v.kind}", onClick = onOpenJar)
                        .padding(12.dp),
                ) {
                    Text(v.area, style = MaterialTheme.typography.titleMedium, color = Glass.Ink)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (open) "${v.kind} · open" else "${v.kind} · ${v.unlock} dew",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (open) Glass.Moss else Glass.Muted,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
    }
}

/** Jar, carboy and tank joined by tubes. */
@Composable
private fun GlasshouseScene(engine: Engine, modelLoader: ModelLoader, modifier: Modifier) {
    SceneView(
        modifier = modifier,
        engine = engine,
        modelLoader = modelLoader,
        surfaceType = SurfaceType.TextureSurface,
        isOpaque = false,
        autoCenterContent = false,
        cameraManipulator = rememberCameraManipulator(
            orbitHomePosition = Position(x = 0.2f, y = 1.6f, z = 3.9f),
            targetPosition = Position(x = 0f, y = 0.45f, z = 0f),
        ),
    ) {
        rememberModelInstance(modelLoader, "models/jar.glb")?.let {
            ModelNode(modelInstance = it, autoAnimate = false, position = Position(x = -1.1f), scale = Scale(0.8f))
        }
        rememberModelInstance(modelLoader, "models/carboy.glb")?.let {
            ModelNode(modelInstance = it, autoAnimate = false, position = Position(x = 0f, z = -0.35f))
        }
        rememberModelInstance(modelLoader, "models/tank.glb")?.let {
            ModelNode(modelInstance = it, autoAnimate = false, position = Position(x = 1.2f, z = 0.1f), rotation = Rotation(y = -20f))
        }
        rememberModelInstance(modelLoader, "models/tube.glb")?.let {
            ModelNode(modelInstance = it, autoAnimate = false, position = Position(x = -0.55f, y = 0.55f, z = -0.15f), rotation = Rotation(y = 18f), scale = Scale(0.75f, 1f, 1f))
        }
        rememberModelInstance(modelLoader, "models/tube.glb")?.let {
            ModelNode(modelInstance = it, autoAnimate = false, position = Position(x = 0.6f, y = 0.3f, z = -0.1f), rotation = Rotation(y = -22f), scale = Scale(0.6f, 1f, 1f))
        }
    }
}
