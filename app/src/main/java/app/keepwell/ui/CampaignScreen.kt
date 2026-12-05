package app.keepwell.ui

import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.keepwell.core.Campaign
import app.keepwell.core.GameState
import app.keepwell.core.Gates
import app.keepwell.core.Target
import app.keepwell.core.Troop
import app.keepwell.core.Village

/**
 * The map of the lands around the village, drawn by Godot (CampaignScene). Places not yet open sit
 * under cloud. Tapping a place shows what holds it and what it pays.
 */
@Composable
fun CampaignScreen(vm: GameViewModel, insets: PaddingValues) {
    val s = vm.state
    // Taking a place moves the selection on to the next goal.
    var picked by remember(s.taken) { mutableStateOf(nextGoal(s)?.id ?: Campaign.TARGETS.first().id) }
    val target = Campaign.target(picked) ?: Campaign.TARGETS.first()
    // The map shown is the picked place's campaign; the header switches between opened campaigns.
    val map = target.campaign
    val places = Campaign.of(map)

    Box(Modifier.fillMaxSize()) {
        CampaignScene(s, map, picked) { picked = it }
        Scrims(top = 160.dp, bottom = 0.dp)
        Column(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding())) {
            Column(Modifier.padding(start = 24.dp, top = 10.dp, end = 24.dp)) {
                Text(Campaign.CAMPAIGNS[map] ?: "Campaign", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
                val takenCount = places.count { Campaign.taken(s, it) }
                Text(
                    "$takenCount of ${places.count { !it.repeatable }} places taken. Iron and relics only come from war.",
                    style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
                )
                // Once a second map opens, a line under the title crosses to the other one.
                val other = Campaign.CAMPAIGNS.keys.firstOrNull { it != map && Campaign.opened(s, it) }
                if (other != null) {
                    Text(
                        "To ${Campaign.CAMPAIGNS[other]} ›",
                        style = MaterialTheme.typography.titleSmall, color = Glass.Moss,
                        modifier = Modifier.padding(top = 6.dp).clickable(role = Role.Button) {
                            picked = (nextGoal(s, other) ?: Campaign.of(other).first()).id
                        },
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            TargetCard(vm, target)
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** The target to suggest first: the first open one not yet taken, on campaign [map] or on any. */
private fun nextGoal(s: GameState, map: Int? = null): Target? {
    val ts = if (map == null) Campaign.TARGETS else Campaign.of(map)
    return ts.firstOrNull { Campaign.open(s, it) && !Campaign.taken(s, it) && !it.repeatable }
        ?: ts.firstOrNull { it.repeatable && Campaign.open(s, it) }
}

@Composable
private fun TargetCard(vm: GameViewModel, t: Target) {
    val s = vm.state
    val open = Campaign.open(s, t)
    val taken = Campaign.taken(s, t)
    val stars = s.stars[t.id] ?: 0
    val ready = Troop.entries.sumOf { Village.ready(s, it) }
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().pane(RoundedCornerShape(24.dp)).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (open) t.name else "Beyond the fog", style = MaterialTheme.typography.titleLarge, color = Glass.Ink)
                Text("Level ${t.age}", style = MaterialTheme.typography.labelMedium, color = Glass.Label)
            }
            if (open) Stars(stars, 20)
        }
        Spacer(Modifier.height(6.dp))
        if (!open) {
            val before = Campaign.target(t.after ?: "")
            Text("Take ${before?.name ?: "the places before it"} to see what lies here.", style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
            return@Column
        }
        Text(t.blurb, style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
        Spacer(Modifier.height(10.dp))
        Text("Held by ${defenders(t)}", style = MaterialTheme.typography.bodySmall, color = Glass.Ink.copy(alpha = 0.85f))
        if (t.advice.isNotEmpty() && !taken) {
            Spacer(Modifier.height(4.dp))
            Text("Scouts: ${t.advice}", style = MaterialTheme.typography.bodySmall, color = Glass.Label)
        }
        Spacer(Modifier.height(10.dp))
        when {
            taken -> Text(
                if (t.tribute.parts.isEmpty()) "Yours." else "Yours. It sends tribute every active day.",
                style = MaterialTheme.typography.bodyMedium, color = Glass.Moss,
            )
            else -> {
                val pays = if (t.repeatable && stars > 0) t.again else t.spoils
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Spoils", style = MaterialTheme.typography.labelMedium, color = Glass.Muted, modifier = Modifier.width(64.dp))
                    CostLine(pays, null)
                }
            }
        }
        if (t.tribute.parts.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tribute", style = MaterialTheme.typography.labelMedium, color = Glass.Muted, modifier = Modifier.width(64.dp))
                CostLine(t.tribute, null)
                Spacer(Modifier.width(6.dp))
                Text("a day", style = MaterialTheme.typography.labelMedium, color = Glass.Muted)
            }
        }
        if (!taken) {
            Spacer(Modifier.height(14.dp))
            val gate = Gates.blocked(s, t, vm.today)
            Pill(
                if (ready == 0) "Nobody is ready" else if (gate != null) "Not yet" else "Attack",
                GlyphKind.Army,
                Modifier.fillMaxWidth(),
                enabled = ready > 0 && gate == null,
                sub = gate ?: if (ready == 0) "Train troops in the Army tab" else if (ready == 1) "1 troop ready" else "$ready troops ready",
            ) { vm.attack(t) }
        }
    }
}

private fun defenders(t: Target): String {
    val counts = t.posts.groupingBy { it.kind }.eachCount()
    // A boss is named, not counted.
    val units = counts.entries.sortedByDescending { it.key.boss }.joinToString(", ") { (k, n) ->
        if (k.boss) k.label else "$n " + if (n == 1) k.label.lowercase() else k.plural
    }
    val towers = t.sites.count { it.damage > 0 }
    return if (towers == 0) units else "$units and ${if (towers == 1) "a tower" else "$towers towers"}"
}
