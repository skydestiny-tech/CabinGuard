package io.github.cabinguard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.belongings.LeftState
import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.demo.DemoSnapshot
import io.github.cabinguard.core.secure.SecureKind
import io.github.cabinguard.resources.*

private enum class CrewTab { TASKS, ZONE, MESSAGES }

/**
 * The phone in each crew member's pocket: tasks routed to whoever works that door and aisle side, the zone's
 * cabin-secure checklist filled in by the sensors, and the crew message thread.
 */
@Composable
fun CrewScreen(state: DemoState) {
    val snap = state.snapshot
    var crewId by remember { mutableStateOf(Crew.PURSER) }
    var tab by remember { mutableStateOf(CrewTab.TASKS) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StatusBar(state)
        Panel(null, accent = CG.cyan) { Text(captionText(snap.caption), color = CG.ink, fontSize = 14.sp, lineHeight = 20.sp) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.widthIn(max = 420.dp).weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ChipRow { for (c in Crew.members) ChoiceChip(c.id, c.id == crewId, { crewId = c.id }) }
                Sub(roleText(crewId))
                ChipRow {
                    ChoiceChip(s(Res.string.tab_tasks), tab == CrewTab.TASKS, { tab = CrewTab.TASKS })
                    ChoiceChip(s(Res.string.tab_zone), tab == CrewTab.ZONE, { tab = CrewTab.ZONE })
                    ChoiceChip(s(Res.string.tab_messages), tab == CrewTab.MESSAGES, { tab = CrewTab.MESSAGES })
                }
                when (tab) {
                    CrewTab.TASKS -> Tasks(state, crewId)
                    CrewTab.ZONE -> Zone(state, crewId)
                    CrewTab.MESSAGES -> Messages(snap, crewId)
                }
            }
        }
        Sub(s(Res.string.crew_phone_note))
    }
}

@Composable
private fun roleText(id: String): String = when (Crew.member(id).role) {
    io.github.cabinguard.core.cabin.CrewRole.PURSER -> s(Res.string.role_purser)
    io.github.cabinguard.core.cabin.CrewRole.BUSINESS -> s(Res.string.role_business)
    io.github.cabinguard.core.cabin.CrewRole.CART_1, io.github.cabinguard.core.cabin.CrewRole.CART_2 -> s(Res.string.role_cart)
    io.github.cabinguard.core.cabin.CrewRole.MID_CABIN -> s(Res.string.role_mid)
}

@Composable
private fun Tasks(state: DemoState, crewId: String) {
    val snap = state.snapshot
    val sec = snap.secure
    var any = false
    // cabin secure: my zone, then (purser) the cabin
    if (sec != null && crewId !in sec.reported) {
        any = true
        val open = sec.checklists[crewId].orEmpty().filter { !it.ok }
        EdgeCard(if (open.isEmpty()) CG.ok else CG.caut) {
            Text(if (open.isEmpty()) s(Res.string.task_zone_ready) else s(Res.string.task_secure_zone, secureKindText(sec.kind)), color = CG.ink, fontWeight = FontWeight.Bold)
            for (l in open) Sub("${secureItemText(l.item)}: ${l.open.take(4).map { checkItemText(it) }.joinToString(", ")}")
            ActionButton(s(Res.string.report_zone), { state.act { reportZone(crewId) } }, CG.ok, primary = true, enabled = open.isEmpty())
        }
    }
    if (sec != null && crewId == Crew.PURSER && sec.reported.size == Crew.members.size && sec.cabinReadyAtMs == null) {
        any = true
        EdgeCard(CG.ok) {
            Text(s(Res.string.task_tell_fd), color = CG.ink, fontWeight = FontWeight.Bold)
            ActionButton(s(Res.string.report_cabin), { state.act { reportCabin() } }, CG.ok, primary = true)
        }
    }
    // alerts for my door and aisle side; the purser also sees every warning
    val mine = snap.alerts.filter { it.place.assignee == crewId || (crewId == Crew.PURSER && it.severity == Severity.WARNING) }
    for (a in mine.filter { !it.heldInCriticalPhase(snap.critical) }) { any = true; AlertCard(a, snap.critical, state) }
    // seat for turbulence, take-off and landing
    if (snap.beltSign) {
        any = true
        val seated = snap.crew.firstOrNull { it.id == crewId }?.seated == true
        EdgeCard(if (seated) CG.ok else CG.caut) {
            Text(if (seated) s(Res.string.task_seated, crewId) else s(Res.string.task_sit, crewId), color = CG.ink, fontWeight = FontWeight.Bold)
            snap.turbulence.secondsToOnset?.let { if (it > 0) Sub(s(Res.string.turb_onset_in) + " " + io.github.cabinguard.core.util.formatMinSec(it), CG.caut) }
        }
    }
    // belongings at my door
    for (item in snap.left.filter { it.exitDoor == crewId && (it.state == LeftState.LEFT || it.state == LeftState.COMING_BACK) }) {
        any = true
        EdgeCard(CG.warn) {
            val what = item.pocket?.let { k -> pocketText(k) } ?: s(Res.string.bag)
            val back = item.state == LeftState.COMING_BACK
            Text(if (back) s(Res.string.task_hand_over, what) else s(Res.string.task_collect, what), color = CG.ink, fontWeight = FontWeight.Bold)
            Sub(s(Res.string.left_where, item.location, item.owner?.toString() ?: "-") + if (back) " · " + s(Res.string.left_coming_back) else "")
            if (back) ActionButton(s(Res.string.handed_over), { state.act { handOver(item.id) } }, CG.ok, primary = true)
        }
    }
    val held = mine.filter { it.heldInCriticalPhase(snap.critical) }
    if (held.isNotEmpty()) {
        Sub(s(Res.string.held_count, held.size.toString()), CG.dim)
        for (a in held) Sub("· ${alertTitle(a.type)} · ${placeText(a.place)}", CG.dim)
    }
    if (!any && held.isEmpty()) Empty(s(Res.string.nothing_for_you))
}

@Composable
private fun Zone(state: DemoState, crewId: String) {
    val snap = state.snapshot
    val zone = Crew.zone(crewId)
    val sec = snap.secure
    if (sec != null) {
        Panel(secureKindText(sec.kind), accent = if (crewId in sec.reported) CG.ok else CG.caut) {
            for (l in sec.checklists[crewId].orEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(secureItemText(l.item), color = CG.ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(if (l.ok) "OK" else l.open.size.toString(), color = if (l.ok) CG.ok else CG.caut, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                if (!l.ok) Sub(l.open.take(6).map { checkItemText(it) }.joinToString(", "))
            }
            val rep = sec.reported[crewId]
            if (rep != null) Sub(s(Res.string.reported_at, clock(rep)), CG.ok)
            else ActionButton(s(Res.string.report_zone), { state.act { reportZone(crewId) } }, CG.ok, primary = true, enabled = sec.checklists[crewId].orEmpty().all { it.ok })
            if (sec.kind == SecureKind.BEFORE_TAKEOFF) {
                val have = snap.equipment[crewId].orEmpty()
                for (e in Crew.equipment(crewId)) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(equipmentText(e), color = CG.ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    if (e in have) Text("✓", color = CG.ok) else ActionButton(s(Res.string.mark_checked), { state.act { checkEquipment(crewId, e) } })
                }
            }
        }
    }
    Panel(s(Res.string.zone_title, crewId, zone.rows?.let { "${it.first}–${it.last}" } ?: "-")) {
        val pax = snap.passengers.associateBy { it.seat }
        val onBoard = zone.seats.count { pax[it.id]?.occupied == true }
        KeyValue(s(Res.string.zone_seated), "$onBoard / ${zone.seats.size}")
        for (l in zone.lavatories) {
            val lv = snap.lavatories.first { it.id == l.id }
            KeyValue(s(Res.string.place_lav, l.id.toString()), if (lv.still) s(Res.string.lav_still) else if (lv.occupied) s(Res.string.lav_occupied) else s(Res.string.lav_vacant), if (lv.still) CG.warn else if (lv.occupied) CG.caut else CG.ok)
        }
        KeyValue(s(Res.string.place_door, crewId), if (snap.doorsArmed[crewId] == true) s(Res.string.armed) else s(Res.string.disarmed))
        ZoneGrid(snap, crewId)
        Sub(s(Res.string.zone_grid_note))
    }
}

/** A compact seat grid of the zone: one row of squares per seat row. */
@Composable
private fun ZoneGrid(snap: DemoSnapshot, crewId: String) {
    val pax = snap.passengers.associateBy { it.seat }
    val rows = Crew.zone(crewId).seats.groupBy { it.row }.entries.sortedBy { it.key }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for ((r, seats) in rows.map { it.key to it.value }) Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("$r", color = CG.dim, fontSize = 10.sp, modifier = Modifier.width(22.dp))
            for (st in seats.sortedBy { it.y }) {
                val p = pax[st.id]
                val c = when {
                    p == null || p.gone -> CG.line
                    p.help != null || p.unwell -> CG.warn
                    !p.occupied -> CG.dim
                    snap.beltSign && !p.buckled -> CG.caut
                    p.activity == io.github.cabinguard.core.sensing.Activity.SLEEPING -> CG.sleep
                    else -> CG.ok
                }
                Box(
                    Modifier.size(22.dp).clip(RoundedCornerShape(4.dp)).background(c.copy(alpha = 0.3f))
                        .border(if (p?.assist != null) 2.dp else 1.dp, if (p?.assist != null) CG.cyan else c, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text("${st.id.letter}", color = Color.White, fontSize = 9.sp) }
            }
        }
    }
}

@Composable
private fun Messages(snap: DemoSnapshot, crewId: String) {
    val list = snap.messages.filter { it.to == crewId || it.to == "ALL" || it.from == crewId || crewId == Crew.PURSER }
    if (list.isEmpty()) Empty(s(Res.string.nothing_yet))
    for (m in list.take(30)) {
        EdgeCard(if (m.from == "FD") CG.call else if (m.from == crewId) CG.cyan else CG.line) {
            Row { Text("${whoText(m.from)} → ${whoText(m.to)}", color = CG.mute, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Text(clock(m.atMs), color = CG.dim, fontSize = 11.sp) }
            Text(messageText(m), color = CG.ink, fontSize = 13.sp)
        }
    }
}
