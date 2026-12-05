package app.keepwell.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.keepwell.core.Campaign
import app.keepwell.core.Nudges
import app.keepwell.core.Gates
import app.keepwell.core.Troop
import app.keepwell.core.Village
import app.keepwell.core.describe
import app.keepwell.ui.kit.coachTarget
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.CssRadial
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.kwFrame

/**
 * Where war starts: the next place in the campaign with its attack, the army, and the defence of
 * the village. Both fights only ever start from here or the map.
 */
@Composable
fun BattleSheet(vm: GameUi, visible: Boolean, onClose: () -> Unit, onMap: () -> Unit, onArmy: () -> Unit) {
    val s = vm.state
    val goal = nextGoal(s)
    val ready = Troop.entries.sumOf { Village.ready(s, it) }
    Sheet(visible, onClose, "Battle") {
        val map = goal?.campaign ?: Campaign.CAMPAIGNS.keys.last { Campaign.opened(s, it) }
        val takenCount = Campaign.of(map).count { Campaign.taken(s, it) }
        SectionLabel("${mapName(map)} · $takenCount taken")
        if (goal != null) {
            val stars = s.stars[goal.id] ?: 0
            TapRow(null, vertical = 8.dp) {
                Box(
                    Modifier.size(96.dp, 80.dp).kwFrame(
                        Corners(10.dp), CssRadial(0.6f, 0.45f, false, listOf(0f to Color(0xFFA9C77A), 1f to Color(0xFF5E8A40))),
                        rings = listOf(Ring(2.dp, KwColors.Bronze), Ring(3.dp, KwColors.Outline)),
                    ),
                    contentAlignment = Alignment.Center,
                ) { KwIconImage(KwIcon.Campaign, 56.dp) }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BasicText(goal.name, Modifier.weight(1f, fill = false), style = Kw.type.titleLarge.copy(color = KwColors.Ink), maxLines = 1)
                        Chip(if (goal.repeatable && stars > 0) "Again" else "Next")
                    }
                    Note("Held by ${defenders(goal)}", Modifier.padding(top = 3.dp), small = true)
                    CostRow(if (goal.repeatable && stars > 0) goal.again else goal.spoils, null, Modifier.padding(top = 5.dp))
                }
            }
            val gate = Gates.blocked(s, goal, vm.today)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KwButton("Map", { onClose(); onMap() }, tone = ButtonTone.Gold, icon = KwIcon.Campaign)
                ActButton(if (gate != null) "Not yet" else "Attack", { onClose(); vm.attack(goal) }, Modifier.weight(1f).coachTarget("attack"), enabled = ready > 0 && gate == null, icon = KwIcon.Battle)
            }
            if (ready == 0) Warning("Nobody is in camp. Train troops in the army first.", Modifier.padding(top = 6.dp, start = 4.dp))
            else if (gate != null) Warning(gate, Modifier.padding(top = 6.dp, start = 4.dp))
        } else {
            TapRow(null) { RowText("Every place is taken", "More lands open at the next Hearth level.", Modifier.weight(1f)) }
            KwButton("Map", { onClose(); onMap() }, Modifier.padding(top = 12.dp), tone = ButtonTone.Gold, icon = KwIcon.Campaign)
        }
        ArmyLine(vm, onArmy)
        Spacer(Modifier.height(12.dp))
        val paid = s.defendedOn == vm.today
        TapRow(null) {
            KwIconImage(KwIcon.Defend, 40.dp)
            RowText(
                "Hold the village",
                if (paid) "Today's reward is paid" else "Pays ${Campaign.defenceReward(Village.hearth(s)).describe()}",
                Modifier.weight(1f),
            )
            KwButton(if (paid) "Defend again" else "Defend", { onClose(); vm.defend() }, tone = ButtonTone.Blue, size = ButtonSize.Small)
        }
        if (vm.raiders) {
            Spacer(Modifier.height(8.dp))
            TapRow(null) {
                KwIconImage(KwIcon.Battle, 40.dp)
                RowText("Raiders", "At the fog edge. Optional: up to ${Nudges.most(Village.hearth(s))} iron, more the more stands", Modifier.weight(1f))
                KwButton("Fight", { onClose(); vm.fightRaiders() }, tone = ButtonTone.Crimson, size = ButtonSize.Small)
            }
            Note("${Nudges.scoutLine(s)} Or let them leave at midnight.", Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp), small = true, color = KwColors.InkSoft)
        }
        // The scout report, so the owner can place towers and pick troops for who is coming.
        Note(Campaign.scoutLine(Campaign.waves(Village.hearth(s))) + if (s.watch.wisp) " A wisp from the night watch joins you." else "", Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp), small = true, color = KwColors.InkSoft)
        Note(
            "Whatever breaks in a defence is repaired at once, win or lose. Troops sent into an attack are spent.",
            Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp), small = true,
        )
    }
}
