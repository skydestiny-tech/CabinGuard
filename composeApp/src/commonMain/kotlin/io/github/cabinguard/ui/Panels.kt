package io.github.cabinguard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.DemoState
import io.github.cabinguard.core.alerts.Alert
import io.github.cabinguard.core.alerts.AlertStatus
import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.demo.DemoSnapshot
import io.github.cabinguard.core.sensing.TurbulenceLevel
import io.github.cabinguard.core.util.formatMinSec
import io.github.cabinguard.resources.*

/* Panels shared by several pages. */

@Composable
fun layerText(l: MapLayer): String = when (l) {
    MapLayer.PHONES -> s(Res.string.layer_phones)
    MapLayer.BELTS -> s(Res.string.layer_belts)
    MapLayer.ACTIVITY -> s(Res.string.layer_activity)
    MapLayer.CLIMATE -> s(Res.string.layer_climate)
    MapLayer.HYGIENE -> s(Res.string.layer_hygiene)
    MapLayer.ITEMS -> s(Res.string.layer_items)
    MapLayer.EXITS -> s(Res.string.layer_exits)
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
        ChipRow {
            if (a.status == AlertStatus.OPEN) ActionButton(s(Res.string.acknowledge), { state.act { acknowledge(a.id) } }, CG.severity(a.severity), primary = true)
            else Sub(s(Res.string.acknowledged), CG.ok)
            ActionButton(s(Res.string.done), { state.act { resolve(a.id) } })
            if (onLocate != null && (a.place.seat != null || a.place.lavatory != null || a.place.door != null)) ActionButton(s(Res.string.locate), onLocate)
        }
    }
}

/** The forecast, the plan that fits it and the zones as the phones feel them. */
@Composable
fun TurbulencePanel(snap: DemoSnapshot) {
    val tw = snap.turbulence
    val plan = tw.plan
    val active = tw.forecastLevel != null || tw.zones.values.any { it >= TurbulenceLevel.LIGHT }
    Panel(s(Res.string.turb_title), accent = if (active) CG.caut else CG.line) {
        tw.secondsToOnset?.let { if (it > 0) KeyValue(s(Res.string.turb_onset_in), formatMinSec(it), CG.caut) }
        tw.secureAheadS?.let { KeyValue(s(Res.string.turb_secure_ahead), formatMinSec(it), CG.ok) }
        for ((z, l) in tw.zones) KeyValue(zoneText(z), if (l == TurbulenceLevel.NONE) s(Res.string.turb_calm) else levelText(l), if (l >= TurbulenceLevel.MODERATE) CG.caut else CG.mute)
        if (plan != null) {
            Sub(s(Res.string.turb_plan, formatMinSec(plan.needSeconds), formatMinSec(plan.leadSeconds)))
            for (st in plan.steps) Text((if (st.done) "✓ " else "○ ") + planStepText(st), color = if (st.done) CG.ok else CG.ink, fontSize = 13.sp)
        } else if (!active) Empty(s(Res.string.turb_quiet))
    }
}

/** The secure-cabin round: who has reported, who still has open items. */
@Composable
fun SecurePanel(snap: DemoSnapshot) {
    val sec = snap.secure
    Panel(sec?.let { secureKindText(it.kind) } ?: s(Res.string.secure_title), accent = if (sec?.cabinReadyAtMs != null) CG.ok else CG.line) {
        if (sec == null) Empty(s(Res.string.secure_none))
        else {
            ChipRow {
                for (c in Crew.members) {
                    val rep = c.id in sec.reported
                    val open = sec.checklists[c.id].orEmpty().count { !it.ok }
                    Pill(if (rep) "${c.id} ✓" else "${c.id} $open", if (rep) CG.ok else if (open == 0) CG.cyan else CG.caut)
                }
            }
            Sub(if (sec.cabinReadyAtMs != null) s(Res.string.cabin_ready, clock(sec.cabinReadyAtMs!!)) else s(Res.string.zones_reported, sec.reported.size.toString()))
        }
    }
}

@Composable
fun MessagesPanel(snap: DemoSnapshot, limit: Int = 8) {
    Panel(s(Res.string.messages_title)) {
        if (snap.messages.isEmpty()) Empty(s(Res.string.nothing_yet))
        for (m in snap.messages.take(limit)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(clock(m.atMs), color = CG.dim, fontSize = 12.sp, modifier = Modifier.width(44.dp))
            Text("${whoText(m.from)} → ${whoText(m.to)}: ${messageText(m)}", color = CG.ink, fontSize = 12.sp, modifier = Modifier.weight(1f))
        }
    }
}
