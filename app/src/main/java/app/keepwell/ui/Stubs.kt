package app.keepwell.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.keepwell.core.GameState
import com.google.android.filament.Engine
import io.github.sceneview.loaders.ModelLoader

@Composable fun VillageScene(engine: Engine, modelLoader: ModelLoader, s: GameState, modifier: Modifier = Modifier, working: Boolean = false) { Box(modifier) }

/** Which sheet is open. The sheets are drawn at the app's top level, over the nav bar. */
class Overlays {
    var editing by androidx.compose.runtime.mutableStateOf<Draft?>(null)
}
