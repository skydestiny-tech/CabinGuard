package io.github.cabinguard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.DemoState
import io.github.cabinguard.core.alerts.Alert
import io.github.cabinguard.core.alerts.AlertStatus
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.demo.Chapter
import io.github.cabinguard.core.demo.DemoSnapshot
import io.github.cabinguard.core.sensing.TurbulenceLevel
import io.github.cabinguard.core.twin.TwinRenderer
import io.github.cabinguard.core.twin.TwinView
import io.github.cabinguard.core.util.formatMinSec
import io.github.cabinguard.resources.*

/** The purser's view: the cabin twin, the story, the alerts and the plans the rules make. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CabinScreen(state: DemoState) {
    val snap = state.snapshot
    var layer by remember { mutableStateOf(MapLayer.BELTS) }
    var selected by remember { mutableStateOf<SeatId?>(null) }
    var twin3d by remember { mutableStateOf(true) }
    var view by remember { mutableStateOf(TwinView.ORBIT) }
    val renderer = remember { TwinRenderer() }
    val effectiveLayer = if (snap.evacuation != null || snap.evacPlan != null) MapLayer.EXITS else layer
    LaunchedEffect(selected) {
        selected?.let { val st = A350.seat(it); renderer.camera.flyTo(st.x, st.y) }
    }
    val locate: (Alert) -> Unit = { a ->
        twin3d = true
        val pl = a.place
        val seat = pl.seat
        when {
            seat != null -> { selected = seat; val st = A350.seat(seat); renderer.camera.flyTo(st.x, st.y) }
            pl.lavatory != null -> A350.lavatories.firstOrNull { it.id == pl.lavatory }?.let { renderer.camera.flyTo(it.x, it.y) }
            pl.door != null -> A350.doors.firstOrNull { it.id == pl.door }?.let { renderer.camera.flyTo(it.x, it.side.sign * 2.4) }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StatusBar(state)
        ChipRow {
            Text(s(Res.string.jump_to), color = CG.mute, fontSize = 12.sp)
            for (c in Chapter.entries) ChoiceChip(chapterText(c), c == snap.chapter, { state.act { jumpTo(c) } })
        }
        Panel(null, accent = CG.cyan) {
            Text(captionText(snap.caption), color = CG.ink, fontSize = 15.sp, lineHeight = 21.sp)
        }
        Panel(s(Res.string.cabin_twin_title)) {
            ChipRow {
                ChoiceChip(s(Res.string.twin_3d), twin3d, { twin3d = true })
                ChoiceChip(s(Res.string.twin_2d), !twin3d, { twin3d = false })
                Text("·", color = CG.dim)
                for (l in MapLayer.entries) ChoiceChip(layerText(l), l == effectiveLayer, { layer = l })
            }
            if (twin3d) {
                ChipRow {
                    for (v in TwinView.entries) ChoiceChip(viewText(v), v == view, { view = v; renderer.camera.setView(v) })
                    ActionButton("−", { renderer.camera.zoomBy(1 / 1.5) })
                    ActionButton("+", { renderer.camera.zoomBy(1.5) })
                    ActionButton(s(Res.string.twin_reset), { view = TwinView.ORBIT; selected = null; renderer.camera.setView(TwinView.ORBIT) })
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val h = if (maxWidth >= 860.dp) 470.dp else 340.dp
                    CabinTwin(
                        snap, effectiveLayer, selected, { selected = if (selected == it) null else it }, renderer,
                        Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(10.dp)).background(Color(0xFF06090D)),
                    )
                }
                Sub(s(Res.string.twin_hint))
            } else {
                CabinMap(snap, effectiveLayer, selected, { selected = if (selected == it) null else it })
            }
            Legend(effectiveLayer)
            selected?.let { SeatDetail(snap, it) }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 860.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(12.dp)) { AlertsPanel(state, locate) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { SidePanels(snap) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AlertsPanel(state, locate)
                    SidePanels(snap)
                }
            }
        }
        Sub(s(Res.string.disclaimer), CG.dim)
    }
}

@Composable
fun StatusBar(state: DemoState) {
    val snap = state.snapshot
    ChipRow {
        Text("CG 350 · A350-900", color = CG.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Pill(phaseText(snap.phase), CG.cyan)
        Pill(if (snap.altitudeFt >= 18_000) "FL${snap.altitudeFt / 100}" else s(Res.string.feet, (snap.altitudeFt / 10 * 10).toString()), CG.mute)
        Pill(if (snap.beltSign) s(Res.string.belts_on) else s(Res.string.belts_off), if (snap.beltSign) CG.caut else CG.dim, filled = snap.beltSign)
        if (snap.critical) Pill(s(Res.string.safety_only), CG.cyan)
        Pill(clock(snap.nowMs), CG.mute)
        ActionButton(if (state.playing) s(Res.string.pause) else s(Res.string.play), { state.playing = !state.playing })
        ActionButton(s(Res.string.restart), { state.act { jumpTo(Chapter.PHONE_HEAT) } })
    }
}

@Composable
private fun layerText(l: MapLayer): String = when (l) {
    MapLayer.BELTS -> s(Res.string.layer_belts)
    MapLayer.ACTIVITY -> s(Res.string.layer_activity)
    MapLayer.HEAT -> s(Res.string.layer_heat)
    MapLayer.EXITS -> s(Res.string.layer_exits)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(layer: MapLayer) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        when (layer) {
            MapLayer.BELTS -> {
                Pill(s(Res.string.legend_fastened), CG.ok); Pill(s(Res.string.legend_open), CG.caut); Pill(s(Res.string.legend_away), CG.dim)
            }
            MapLayer.ACTIVITY -> for (a in io.github.cabinguard.core.sensing.Activity.entries) Pill(activityText(a), CG.activity(a))
            MapLayer.HEAT -> {
                Pill(s(Res.string.legend_normal), androidx.compose.ui.graphics.Color(0xFF2E5E7A)); Pill("37 °C+", CG.caut); Pill("40 °C+", CG.warn); Pill(s(Res.string.legend_not_shared), CG.dim)
            }
            MapLayer.EXITS -> for (d in A350.doors) Pill(d.id, CG.door(d.id))
        }
    }
    if (layer == MapLayer.ACTIVITY) Sub(s(Res.string.activity_note))
}

@Composable
private fun SeatDetail(snap: DemoSnapshot, id: SeatId) {
    val p = snap.passengers.firstOrNull { it.seat == id }
    val seat = A350.seat(id)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(s(Res.string.seat_title, id.toString(), seat.cabinClass.configuration), color = CG.ink, fontWeight = FontWeight.Bold)
        if (p == null || p.gone) {
            Sub(s(Res.string.seat_empty))
        } else {
            KeyValue(s(Res.string.seat_now), activityText(p.activity))
            KeyValue(s(Res.string.seat_belt), if (!p.occupied) s(Res.string.legend_away) else if (p.buckled) s(Res.string.legend_fastened) else s(Res.string.legend_open))
            p.temperatureC?.let { KeyValue(s(Res.string.seat_phone), "${(it * 10).toInt() / 10.0} °C") }
            p.assist?.let { KeyValue(s(Res.string.seat_assist), assistText(it), CG.cyan) }
            KeyValue(s(Res.string.seat_door), A350.nearestDoor(id).id)
            KeyValue(s(Res.string.seat_crew), Crew.forSeat(id).id)
        }
    }
}

@Composable
fun AlertsPanel(state: DemoState, onLocate: ((Alert) -> Unit)? = null) {
    val snap = state.snapshot
    Panel(s(Res.string.alerts_title, snap.alerts.size.toString())) {
        if (snap.alerts.isEmpty()) Empty(s(Res.string.no_alerts))
        for (a in snap.alerts) AlertCard(a, snap.critical, state, onLocate?.let { f -> { f(a) } })
    }
}

@Composable
fun AlertCard(a: Alert, critical: Boolean, state: DemoState, onLocate: (() -> Unit)? = null) {
    val held = a.heldInCriticalPhase(critical)
    EdgeCard(CG.severity(a.severity)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(severityText(a.severity), CG.severity(a.severity), filled = a.status == AlertStatus.OPEN)
            Text(alertTitle(a.type), color = CG.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        }
        Sub("${placeText(a.place)} · ${alertDetail(a)}".trimEnd(' ', '·'))
        Sub(s(Res.string.goes_to, a.place.assignee, formatMinSec((state.snapshot.nowMs - a.raisedAtMs) / 1000.0)) + if (held) " · " + s(Res.string.held) else "", if (held) CG.dim else CG.mute)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (a.status == AlertStatus.OPEN) ActionButton(s(Res.string.acknowledge), { state.act { acknowledge(a.id) } }, CG.severity(a.severity), primary = true)
            else Sub(s(Res.string.acknowledged), CG.ok)
            ActionButton(s(Res.string.done), { state.act { resolve(a.id) } })
            if (onLocate != null && (a.place.seat != null || a.place.lavatory != null || a.place.door != null)) ActionButton(s(Res.string.locate), onLocate)
        }
    }
}

@Composable
private fun SidePanels(snap: DemoSnapshot) {
    val tw = snap.turbulence
    val plan = tw.plan
    if (tw.forecastLevel != null || tw.zones.values.any { it >= TurbulenceLevel.MODERATE }) {
        Panel(s(Res.string.turb_title), accent = CG.caut) {
            tw.secondsToOnset?.let { if (it > 0) KeyValue(s(Res.string.turb_onset_in), formatMinSec(it), CG.caut) }
            tw.secureAheadS?.let { KeyValue(s(Res.string.turb_secure_ahead), formatMinSec(it), CG.ok) }
            for ((z, l) in tw.zones) KeyValue(zoneText(z), levelText(l), if (l >= TurbulenceLevel.MODERATE) CG.caut else CG.mute)
            if (plan != null) {
                Sub(s(Res.string.turb_plan, formatMinSec(plan.needSeconds), formatMinSec(plan.leadSeconds)))
                for (st in plan.steps) Text((if (st.done) "✓ " else "○ ") + planStepText(st), color = if (st.done) CG.ok else CG.ink, fontSize = 13.sp)
            }
        }
    }
    snap.secure?.let { sec ->
        Panel(secureKindText(sec.kind), accent = if (sec.cabinReadyAtMs != null) CG.ok else CG.cyan) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in Crew.members) {
                    val rep = c.id in sec.reported
                    val open = sec.checklists[c.id].orEmpty().count { !it.ok }
                    Pill(if (rep) "${c.id} ✓" else "${c.id} $open", if (rep) CG.ok else if (open == 0) CG.cyan else CG.caut)
                }
            }
            Sub(if (sec.cabinReadyAtMs != null) s(Res.string.cabin_ready, clock(sec.cabinReadyAtMs!!)) else s(Res.string.zones_reported, sec.reported.size.toString()))
        }
    }
    Panel(s(Res.string.log_title)) {
        if (snap.messages.isEmpty() && snap.log.isEmpty()) Empty(s(Res.string.nothing_yet))
        for (m in snap.messages.take(6)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(clock(m.atMs), color = CG.dim, fontSize = 12.sp, modifier = Modifier.width(44.dp))
            Text("${whoText(m.from)} → ${whoText(m.to)}: ${messageText(m)}", color = CG.ink, fontSize = 12.sp)
        }
    }
}
