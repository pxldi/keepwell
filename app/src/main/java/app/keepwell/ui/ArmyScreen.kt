package app.keepwell.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.keepwell.core.Actions
import app.keepwell.core.GameState
import app.keepwell.core.IsoView
import app.keepwell.core.Kind
import app.keepwell.core.Models
import app.keepwell.core.Troop
import app.keepwell.core.Village
import app.keepwell.core.describe
import com.google.android.filament.Engine
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.loaders.ModelLoader
import kotlin.math.roundToInt

/**
 * The army on parade: ready troops stand in ranks, the wounded lie at the side until they heal.
 * Below, each troop can be trained and, with a forge, researched.
 */
@Composable
fun ArmyScreen(vm: GameViewModel, engine: Engine, modelLoader: ModelLoader, insets: PaddingValues) {
    val s = vm.state
    Box(Modifier.fillMaxSize()) {
        World {
            // The parade ground fades out at the bottom, so it has no hard edge against the ground.
            Box(
                Modifier.fillMaxWidth().height(insets.calculateTopPadding() + 340.dp)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(0.55f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                    },
            ) { Parade(engine, modelLoader, s) }
        }
        Scrims(top = 150.dp, bottom = 0.dp)
        Column(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding())) {
            Column(Modifier.padding(start = 24.dp, top = 10.dp, end = 24.dp)) {
                Text("Army", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
                val ready = Troop.entries.sumOf { Village.ready(s, it) }
                Text(
                    "$ready ready · ${Village.used(s)} of ${Village.space(s)} space used",
                    style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
                )
            }
            Spacer(Modifier.height(240.dp))
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (s.wounded.values.any { it > 0 }) Wounded(vm)
                for (t in Troop.entries) TroopCard(vm, t)
                Text(
                    "Fallen troops are only wounded. Nobody you train is ever lost.",
                    style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun Parade(engine: Engine, modelLoader: ModelLoader, s: GameState) {
    // The ranks stand around (8, 8); the camera looks at them from the near corner.
    val cam = androidx.compose.runtime.remember { IsoCam(IsoView(targetX = 8f, targetZ = 8.0f, halfHeight = 3.7f), 2f, 6f, 4f..12f) }
    val spots = paradeSpots(s)
    IsoStage(engine, modelLoader, cam) {
        Model(modelLoader, "field", Float3(0f))
        spots.forEachIndexed { i, p ->
            key(i, p.troop, p.wounded) {
                // Ranks face the camera; the wounded lie on their backs.
                Model(
                    modelLoader, Models.unit(p.troop.unit),
                    Float3(p.x, if (p.wounded) 0.12f else 0f, p.z),
                    rotY = if (p.wounded) -45f else 45f,
                    rotX = if (p.wounded) -85f else 0f,
                )
            }
        }
    }
}

private class Spot(val troop: Troop, val wounded: Boolean, val x: Float, val z: Float)

/**
 * One rank per troop, front to back, centred on the screen's horizontal. Screen-right in this view
 * is world (+x, -z) and away from the camera is (-x, -z). At most 8 to a rank.
 */
private fun paradeSpots(s: GameState): List<Spot> {
    val out = mutableListOf<Spot>()
    var rank = 0
    for (t in Troop.entries) {
        val n = Village.ready(s, t).coerceAtMost(8)
        if (n == 0) continue
        for (j in 0 until n) {
            val along = (j - (n - 1) / 2f) * 0.8f
            val back = rank * 1.1f - 0.6f
            out += Spot(t, false, 8f + along * 0.707f - back * 0.707f, 8f - along * 0.707f - back * 0.707f)
        }
        rank++
    }
    // The wounded lie in a row on the left.
    val hurt = Troop.entries.flatMap { t -> List(s.wounded[t] ?: 0) { t } }.take(6)
    // Each lies across the screen, so the body shows its full length; they stack towards the camera.
    hurt.forEachIndexed { j, t ->
        val along = -2.9f + (j % 2) * 1.2f
        val back = 1.4f - (j / 2) * 0.95f
        out += Spot(t, true, 8f + along * 0.707f - back * 0.707f, 8f - along * 0.707f - back * 0.707f)
    }
    return out
}

@Composable
private fun Wounded(vm: GameViewModel) {
    val s = vm.state
    val n = s.wounded.values.sum()
    val cost = Actions.healCost(s)
    Column(Modifier.fillMaxWidth().pane(RoundedCornerShape(24.dp)).padding(18.dp)) {
        Text(if (n == 1) "1 wounded" else "$n wounded", style = MaterialTheme.typography.titleMedium, color = Glass.Ink)
        Text(
            "They heal on your next active day, or after a focus session of ${Village.HEAL_MINUTES} minutes or more.",
            style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
        )
        Spacer(Modifier.height(12.dp))
        Pill("Tend them now", GlyphKind.Food, sub = cost.describe(), solid = false, onClick = vm::heal, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun TroopCard(vm: GameViewModel, t: Troop) {
    val s = vm.state
    val level = Village.troopLevel(s, t)
    val mult = Village.LEVEL_MULT[level - 1]
    val trainBlock = Actions.blockedTrain(s, t)
    val needsBarracks = Village.level(s, Kind.Barracks) < t.barracks
    Column(Modifier.fillMaxWidth().pane(RoundedCornerShape(24.dp)).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.plural.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium, color = Glass.Ink)
                    Spacer(Modifier.width(8.dp))
                    Text("level $level", style = MaterialTheme.typography.labelMedium, color = Glass.Label)
                }
                val have = s.army[t] ?: 0
                val hurt = s.wounded[t] ?: 0
                Text(
                    when {
                        have == 0 -> "None yet"
                        hurt > 0 -> "${Village.ready(s, t)} ready, $hurt wounded"
                        else -> "$have ready"
                    },
                    style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
                )
            }
            Text("${t.space} space", style = MaterialTheme.typography.labelMedium, color = Glass.Muted)
        }
        Spacer(Modifier.height(6.dp))
        val u = t.unit
        Text(
            "${(u.hp * mult).roundToInt()} health · ${(u.damage * mult).roundToInt()} damage · ${role(t)}",
            style = MaterialTheme.typography.bodySmall, color = Glass.Ink.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(12.dp))
        if (needsBarracks) {
            Text(trainBlock ?: "", style = MaterialTheme.typography.bodyMedium, color = Glass.Cap)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CostLine(t.cost, s.store, Modifier.weight(1f))
                Pill("Train", GlyphKind.Plus, solid = trainBlock == null, enabled = true) { vm.train(t) }
            }
            if (trainBlock != null) Text(trainBlock, style = MaterialTheme.typography.bodySmall, color = Glass.Cap, modifier = Modifier.padding(top = 6.dp))
        }
        Research(vm, t)
    }
}

/** The forge row: shown once there is a forge, or as a hint while there is none. */
@Composable
private fun Research(vm: GameViewModel, t: Troop) {
    val s = vm.state
    val level = Village.troopLevel(s, t)
    val forge = Village.level(s, Kind.Forge)
    if (forge == 0 && level == 1) return
    Spacer(Modifier.height(12.dp))
    if (level >= Village.LEVEL_MULT.size) {
        Text("Highest level reached", style = MaterialTheme.typography.bodySmall, color = Glass.Muted)
        return
    }
    val cost = Village.RESEARCH[level - 1]
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Forge: level ${level + 1}", style = MaterialTheme.typography.labelLarge, color = Glass.Ink)
            if (forge < level) Text("Needs forge level $level", style = MaterialTheme.typography.bodySmall, color = Glass.Cap)
            else CostLine(cost, s.store, Modifier.padding(top = 4.dp))
        }
        Pill("Research", GlyphKind.Up, solid = false, enabled = forge >= level) { vm.research(t) }
    }
}

private fun role(t: Troop) = when (t) {
    Troop.Warden -> "fights up close"
    Troop.Archer -> "shoots from range"
    Troop.Rider -> "fast, goes for towers"
}
