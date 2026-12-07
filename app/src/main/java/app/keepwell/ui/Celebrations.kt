package app.keepwell.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.keepwell.core.Feast
import app.keepwell.core.Festivals
import app.keepwell.core.Village
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.FlameMedallion
import app.keepwell.ui.kit.Fanfare
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwFanfare
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.rememberKwHaptics
import kotlinx.coroutines.delay

/** A moment that gets the whole screen: a new Hearth level or the day's festival. */
private sealed class Moment(val id: Int) {
    class Hearth(id: Int, val level: Int) : Moment(id)
    class Festival(id: Int, val feast: Feast) : Moment(id)
}

/**
 * Watches for a new Hearth level and the day's festival starting, and gives each a brief
 * full-screen fanfare ([KwFanfare]), one at a time and never over a battle. A level or festival
 * already there when this first shows, as after a restart, gets none.
 */
@Composable
fun Celebrations(vm: GameUi) {
    val s = vm.state
    val queue = remember { mutableStateListOf<Moment>() }
    var ids by remember { mutableIntStateOf(0) }
    val haptics = rememberKwHaptics()

    val hearth = Village.hearth(s)
    var seenHearth by remember { mutableIntStateOf(hearth) }
    LaunchedEffect(hearth) {
        // The Hearth's own haptics fire in VillageScreen; the fanfare only shows.
        if (hearth > seenHearth) queue += Moment.Hearth(ids++, hearth)
        seenHearth = hearth
    }

    val feast = Festivals.today(s, vm.today)
    var seenFeast by remember { mutableStateOf(feast) }
    LaunchedEffect(feast) {
        val fresh = feast != null && feast != seenFeast
        seenFeast = feast
        // The routine's own moment in the Today list plays first; the festival follows as its
        // bell, market or fire is heard (GameViewModel.checkHabit plays it 1.3 s after the keep).
        if (fresh) { delay(900); queue += Moment.Festival(ids++, feast) }
    }

    val next = queue.firstOrNull() ?: return
    if (vm.fight != null) return
    key(next.id) {
        when (next) {
            is Moment.Hearth -> KwFanfare(
                Fanfare("Hearth level ${next.level}", Village.hearthName(next.level), "New buildings and levels open.") {
                    FlameMedallion(next.level, size = 96.dp)
                },
                onDone = { queue.remove(next) },
            )
            is Moment.Festival -> KwFanfare(
                Fanfare("A whole routine kept", next.feast.label, next.feast.blurb) { FeastBadge(next.feast) },
                onDone = { queue.remove(next) },
                onLand = { haptics.firm() },
            )
        }
    }
}

/** The festival's sign on a gold tablet, as the event tray shows it, larger. */
@Composable
private fun FeastBadge(f: Feast) {
    Box(
        Modifier.size(84.dp).kwFrame(
            Corners(22.dp), KwBrush.disc(KwColors.CoinHi, KwColors.Coin, KwColors.CoinLo, 0.8f),
            rings = listOf(Ring(3.dp, KwColors.Bronze), Ring(4.5.dp, KwColors.Outline)),
        ),
        contentAlignment = Alignment.Center,
    ) {
        KwIconImage(
            when (f) {
                Feast.Bell -> KwIcon.Belltower
                Feast.Market -> KwIcon.Trader
                Feast.Fire -> KwIcon.Flame
            },
            58.dp,
        )
    }
}
