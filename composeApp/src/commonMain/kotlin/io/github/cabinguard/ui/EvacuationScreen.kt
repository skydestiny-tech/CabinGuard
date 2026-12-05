package io.github.cabinguard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.DemoState
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.demo.Chapter
import io.github.cabinguard.core.evacuation.EvacPlan
import io.github.cabinguard.core.evacuation.Evacuation
import io.github.cabinguard.core.evacuation.Scenario
import io.github.cabinguard.core.evacuation.Strategy
import io.github.cabinguard.core.util.formatMinSec
import io.github.cabinguard.resources.*

/**
 * What-if planning before anyone moves: the same passengers, three ways of choosing doors, for a chosen scenario.
 * During the demo's evacuation the live run is shown on the twin.
 */
@Composable
fun EvacuationScreen(state: DemoState) {
    val snap = state.snapshot
    var scenario by remember { mutableStateOf(Scenario.RIGHT_SIDE_FIRE) }
    var plan by remember { mutableStateOf<EvacPlan?>(null) }
    LaunchedEffect(scenario) {
        plan = null
        // The flight is only touched from the UI thread; three queue simulations take a few milliseconds.
        withFrameMillis { }
        plan = state.flight.planEvacuation(scenario)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StatusBar(state)
        Panel(s(Res.string.evac_title)) {
            Sub(s(Res.string.evac_intro))
            ChipRow { for (sc in Scenario.entries) ChoiceChip(scenarioText(sc), sc == scenario, { scenario = sc }) }
            val p = plan
            if (p == null) {
                Sub(s(Res.string.evac_computing))
            } else {
                Sub(s(Res.string.evac_people, p.people.toString()))
                val max = p.results.maxOf { it.seconds }.coerceAtLeast(Evacuation.CERTIFICATION_TARGET_S)
                for (r in p.results) {
                    val ours = r.strategy == Strategy.LIVE
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(strategyText(r.strategy), color = if (ours) CG.ok else CG.ink, fontWeight = if (ours) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(formatMinSec(r.seconds), color = if (r.seconds <= Evacuation.CERTIFICATION_TARGET_S) CG.ok else CG.caut, fontWeight = FontWeight.Bold)
                        }
                        Bar((r.seconds / max).toFloat(), if (ours) CG.ok else if (r.seconds <= Evacuation.CERTIFICATION_TARGET_S) CG.cyan else CG.caut, Modifier.fillMaxWidth())
                    }
                }
                Sub(s(Res.string.evac_target, formatMinSec(Evacuation.CERTIFICATION_TARGET_S)))
                KeyValue(s(Res.string.evac_saved), formatMinSec(p.savedVsNearest), CG.ok)
                KeyValue(s(Res.string.evac_rerouted), p.ours.rerouted.toString())
                KeyValue(s(Res.string.evac_live_moves), p.ours.liveMoves.toString())
                Text(s(Res.string.evac_per_door), color = CG.mute, fontSize = 12.sp)
                ChipRow {
                    for (d in p.ours.perDoor) Pill("${d.door} ${d.people}", if (d.door in scenario.blocked) CG.warn else CG.door(d.door))
                }
            }
        }
        val ev = snap.evacuation
        Panel(s(Res.string.evac_live_title), accent = if (ev != null) CG.warn else CG.line) {
            if (ev == null) {
                Sub(s(Res.string.evac_live_idle))
                ActionButton(s(Res.string.evac_jump), { state.act { jumpTo(Chapter.EVACUATION) } }, CG.warn)
            } else {
                KeyValue(s(Res.string.evac_elapsed), formatMinSec(ev.finishedS ?: ev.elapsedS), CG.warn)
                KeyValue(s(Res.string.evac_out), "${ev.out} / ${ev.total}")
                KeyValue(s(Res.string.evac_predicted), formatMinSec(ev.predictedS))
                Bar(ev.out.toFloat() / ev.total.coerceAtLeast(1), CG.ok, Modifier.fillMaxWidth())
                ChipRow {
                    for (d in A350.doors) Pill("${d.id} ${ev.perDoor[d.id] ?: 0}", if (d.id in ev.blocked) CG.warn else CG.door(d.id))
                }
            }
            CabinMap(snap, MapLayer.EXITS, null, {})
            Sub(s(Res.string.evac_map_note))
        }
        Sub(s(Res.string.evac_note), CG.dim)
    }
}
