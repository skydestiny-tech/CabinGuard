package io.github.cabinguard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.DemoState
import io.github.cabinguard.core.alerts.AlertType
import io.github.cabinguard.core.belongings.LeftState
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.climate.CabinClimate
import io.github.cabinguard.core.demo.Chapter
import io.github.cabinguard.core.demo.FlightPhase
import io.github.cabinguard.core.hygiene.CleaningPlanner
import io.github.cabinguard.core.sensing.Activity
import io.github.cabinguard.core.util.formatDecimals
import io.github.cabinguard.core.util.formatMinSec
import io.github.cabinguard.resources.*

// ------------------------------------------------------------------ shared twin card

/** The cabin twin as a compact card at the top of a page, with the layer that page is about. */
@Composable
fun PageTwin(state: DemoState, layer: MapLayer, height: Dp = 380.dp) {
    val snap = state.snapshot
    Panel(s(Res.string.twin_title), trailing = { Text(layerText(layer), color = CG.mute, fontSize = 13.sp) }) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val h = if (maxWidth < 700.dp) 300.dp else height
            Box(
                Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(8.dp))
                    .background(Brush.radialGradient(listOf(Color(0xFF122033), Color(0xFF0B1119), Color(0xFF080B10)), radius = 900f)),
            ) {
                CabinTwin(snap, layer, state.selected, { state.selected = if (state.selected == it) null else it }, state.twin, Modifier.fillMaxWidth().height(h))
            }
        }
    }
}

// ------------------------------------------------------------------ monitor

@Composable
fun CrewAlertsPage(state: DemoState) {
    val snap = state.snapshot
    PageColumn {
        Sub(s(Res.string.alerts_page_sub))
        PageTwin(state, MapLayer.PHONES)
        Columns(listOf(1.4f, 1f)) { i, m ->
            if (i == 0) Column(m) { AlertsPanel(state) { locate(state, it) } }
            else Column(m, verticalArrangement = Arrangement.spacedBy(14.dp)) { SecurePanel(snap); MessagesPanel(snap) }
        }
    }
}

@Composable
fun TurbulencePage(state: DemoState) {
    val snap = state.snapshot
    PageColumn {
        Sub(s(Res.string.turb_page_sub))
        ChipRow {
            Text(s(Res.string.try_it), color = CG.mute, fontSize = 13.sp)
            ChoiceChip(chapterText(Chapter.TURBULENCE), snap.chapter == Chapter.TURBULENCE, { state.act { jumpTo(Chapter.TURBULENCE) } })
        }
        PageTwin(state, MapLayer.PHONES)
        Columns(listOf(1f, 1.2f)) { i, m ->
            if (i == 0) Column(m, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                TurbulencePanel(snap)
                Panel(s(Res.string.carts_title)) {
                    val aisle = snap.carts.filter { it.inAisle }
                    if (aisle.isEmpty()) Empty(s(Res.string.carts_none))
                    for (c in aisle) KeyValue(cartName(c.id), if (c.braked) s(Res.string.cart_braked) else if (c.returning) s(Res.string.cart_returning) else s(Res.string.cart_serving), if (c.braked) CG.ok else CG.caut)
                }
            } else TurbulenceChart(state, m)
        }
        Panel(s(Res.string.report_turbulence)) {
            val r = snap.report.turbulence
            if (r.isEmpty()) Empty(s(Res.string.report_no_turbulence))
            for (t in r) {
                KeyValue(levelText(t.level), s(Res.string.report_turb_line, t.durationS.formatDecimals(0), (t.peakG.values.maxOrNull() ?: 0.0).formatDecimals(2)))
                Sub(s(Res.string.report_turb_secure, t.secureAheadS?.let { formatMinSec(it) } ?: "–", t.cartsSecured.toString(), t.carts.toString(), t.crewSeated.toString()))
            }
        }
    }
}

// ------------------------------------------------------------------ cabin systems

@Composable
fun LavatoriesPage(state: DemoState) {
    val snap = state.snapshot
    PageColumn {
        Sub(s(Res.string.lav_sensing))
        PageTwin(state, MapLayer.ACTIVITY, 340.dp)
        Tiles(8, 4, minTile = 140.dp) { i, m -> LavCard(state, snap.lavatories.sortedBy { it.id }[i], m) }
        Columns(listOf(1.3f, 1f)) { i, m ->
            if (i == 0) Panel(s(Res.string.lav_how_title), m) {
                Text(s(Res.string.lav_how_body), color = CG.mute, fontSize = 13.sp, lineHeight = 19.sp)
                FusionRow(s(Res.string.lav_lock), s(Res.string.lav_radar), s(Res.string.lav_result), header = true)
                FusionRow(s(Res.string.lav_locked), s(Res.string.lav_moving), s(Res.string.lav_occupied))
                FusionRow(s(Res.string.lav_not_locked), s(Res.string.lav_moving), s(Res.string.lav_unlocked), CG.cyan)
                FusionRow(s(Res.string.lav_any), s(Res.string.lav_still_30), s(Res.string.lav_check_inside), CG.caut)
                FusionRow(s(Res.string.lav_any), s(Res.string.lav_in_turbulence), s(Res.string.lav_back_to_seat), CG.caut)
                FusionRow(s(Res.string.lav_smoke), "–", s(Res.string.sev_warning), CG.warn)
                Sub(s(Res.string.lav_thresholds_note))
            } else Panel(s(Res.string.report_lavatories), m) {
                for ((id, n) in snap.report.lavatoryVisits.entries.sortedBy { it.key }) KeyValue(s(Res.string.place_lav, id.toString()), s(Res.string.report_visits, n.toString()))
            }
        }
    }
}

@Composable
private fun FusionRow(a: String, b: String, c: String, cColor: Color = CG.ink, header: Boolean = false) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(CG.line))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(a, color = if (header) CG.mute else CG.ink, fontSize = 13.sp, fontWeight = if (header) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
        Text(b, color = if (header) CG.mute else CG.ink, fontSize = 13.sp, fontWeight = if (header) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1.2f))
        Text(c, color = if (header) CG.mute else cColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
    }
}

@Composable
fun DoorsPage(state: DemoState) {
    EvacuationScreen(state) {
        val snap = state.snapshot
        PageTwin(state, MapLayer.EXITS)
        Panel(s(Res.string.doors_title)) {
            Sub(if (snap.phase.airborne) s(Res.string.doors_airborne_note) else s(Res.string.doors_ground_note))
            Tiles(8, 8, minTile = 120.dp) { i, m ->
                val d = A350.doors[i]
                val armed = snap.doorsArmed[d.id] == true
                val alert = snap.alerts.any { it.place.door == d.id }
                val c = when {
                    alert -> CG.warn
                    armed -> if (snap.phase.airborne) CG.ok else CG.cyan
                    else -> if (snap.phase.airborne) CG.warn else CG.mute
                }
                Column(
                    m.clip(RoundedCornerShape(8.dp)).background(CG.panel2).border(1.dp, if (alert) CG.warn else CG.line, RoundedCornerShape(8.dp))
                        .clickable { state.twin.camera.flyTo(d.x, d.side.sign * 2.4) }.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(d.id, color = CG.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(if (armed) s(Res.string.armed) else s(Res.string.disarmed), color = c, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(s(Res.string.door_crew, d.id), color = CG.mute, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun ClimatePage(state: DemoState) {
    val snap = state.snapshot
    val air = CabinClimate.of(snap)
    PageColumn {
        Sub(s(Res.string.climate_sub))
        PageTwin(state, MapLayer.HEAT, 340.dp)
        Tiles(4, 4, minTile = 150.dp) { i, m ->
            if (i < 3) {
                val z = air.zones[i]
                Column(m.clip(RoundedCornerShape(10.dp)).background(CG.card).border(1.dp, if (z.comfortable) CG.line else CG.caut, RoundedCornerShape(10.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(zoneText(z.zone), color = CG.mute, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Pill(if (z.comfortable) s(Res.string.climate_ok) else s(Res.string.climate_check), if (z.comfortable) CG.ok else CG.caut)
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(z.temperatureC.formatDecimals(1), color = CG.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text(" °C", color = CG.mute, fontSize = 13.sp)
                    }
                    Text(s(Res.string.climate_line, "${z.humidityPct}%", z.co2Ppm.toString(), z.passengers.toString()), color = CG.mute, fontSize = 12.sp)
                }
            } else {
                Column(m.clip(RoundedCornerShape(10.dp)).background(CG.card).border(1.dp, CG.line, RoundedCornerShape(10.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s(Res.string.climate_altitude), color = CG.mute, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(thousands(air.cabinAltitudeFt), color = CG.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text(" " + s(Res.string.hud_ft), color = CG.mute, fontSize = 13.sp)
                    }
                    Text(s(Res.string.climate_barometers, air.barometers.toString()), color = CG.mute, fontSize = 12.sp)
                }
            }
        }
        Panel(s(Res.string.climate_how_title)) {
            Text(s(Res.string.climate_how_body), color = CG.mute, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
fun HygienePage(state: DemoState) {
    val r = state.snapshot.report
    PageColumn {
        Sub(s(Res.string.hygiene_sub))
        PageTwin(state, MapLayer.ACTIVITY, 340.dp)
        Columns(listOf(1.2f, 1f)) { i, m ->
            if (i == 0) Panel(s(Res.string.report_cleaning), m) {
                if (r.cleaning.isEmpty()) Empty(s(Res.string.hygiene_after_landing))
                for (step in r.cleaning) KeyValue("${step.priority} · ${cleaningText(step.task)}", s(Res.string.report_units_minutes, step.units.size.toString(), step.minutes(6).toString()))
                Sub(s(Res.string.report_cleaning_note))
            } else Panel(s(Res.string.report_health), m) {
                if (r.unwell.isEmpty()) Empty(s(Res.string.report_nobody_unwell))
                for (u in r.unwell) {
                    KeyValue(s(Res.string.place_seat, u.toString()), s(Res.string.report_contact, CleaningPlanner.contactSeats(listOf(u)).size.toString()), CG.caut)
                    Sub(CleaningPlanner.contactSeats(listOf(u)).joinToString(" "))
                }
            }
        }
    }
}

@Composable
fun BelongingsPage(state: DemoState) {
    val snap = state.snapshot
    PageColumn {
        Sub(s(Res.string.belongings_sub))
        PageTwin(state, MapLayer.BELTS, 340.dp)
        Panel(s(Res.string.report_lost)) {
            if (snap.left.isEmpty()) Empty(s(Res.string.belongings_none_yet))
            for (item in snap.left) {
                val what = item.pocket?.let { k -> pocketText(k) } ?: s(Res.string.bag)
                KeyValue("${item.location} · $what", leftStateText(item.state) + (item.reference?.let { ref -> " · $ref" } ?: ""), when (item.state) {
                    LeftState.RETURNED -> CG.ok
                    LeftState.LOST_AND_FOUND -> CG.caut
                    else -> CG.ink
                })
                if (item.contacts.isNotEmpty()) Sub(item.contacts.map { c -> channelText(c.channel) }.joinToString(" → ") + if (item.wrongBin) " · " + s(Res.string.report_wrong_bin) else "")
            }
        }
        Panel(s(Res.string.belongings_how_title)) {
            Text(s(Res.string.belongings_how_body), color = CG.mute, fontSize = 13.sp, lineHeight = 19.sp)
        }
        ChipRow {
            Text(s(Res.string.try_it), color = CG.mute, fontSize = 13.sp)
            ChoiceChip(chapterText(Chapter.DEPLANING), snap.chapter == Chapter.DEPLANING, { state.act { jumpTo(Chapter.DEPLANING) } })
        }
    }
}

// ------------------------------------------------------------------ service

@Composable
fun MealsPage(state: DemoState) {
    val snap = state.snapshot
    val seated = snap.passengers.filter { it.occupied && !it.gone }
    PageColumn {
        Sub(s(Res.string.meals_sub))
        PageTwin(state, MapLayer.ACTIVITY, 340.dp)
        Tiles(4, 4, minTile = 140.dp) { i, m ->
            val (label, value) = when (i) {
                0 -> s(Res.string.meals_carts) to "${snap.carts.count { it.inAisle }} / ${snap.carts.size}"
                1 -> s(Res.string.act_eating) to "${seated.count { it.activity == Activity.EATING }}"
                2 -> s(Res.string.meals_trays) to "${seated.count { it.trayDown }}"
                else -> s(Res.string.meals_dnd) to "${seated.count { it.doNotDisturb }}"
            }
            Column(m.clip(RoundedCornerShape(10.dp)).background(CG.card).border(1.dp, CG.line, RoundedCornerShape(10.dp)).padding(14.dp)) {
                Text(label, color = CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(value, color = CG.ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }
        Panel(s(Res.string.carts_title)) {
            for (c in snap.carts) {
                val row = A350.rows.minByOrNull { r -> kotlin.math.abs((A350.rowX[r] ?: 0.0) - c.x) }
                KeyValue(
                    cartName(c.id),
                    if (!c.inAisle) s(Res.string.cart_stowed) else listOfNotNull(
                        row?.let { s(Res.string.cart_row, it.toString()) },
                        if (c.braked) s(Res.string.cart_braked) else if (c.returning) s(Res.string.cart_returning) else s(Res.string.cart_serving),
                    ).joinToString(" · "),
                    if (!c.inAisle) CG.mute else if (c.braked) CG.ok else CG.cyan,
                )
            }
            Sub(s(Res.string.meals_note))
        }
    }
}

@Composable
fun BlanketsPage(state: DemoState) {
    val snap = state.snapshot
    PageColumn {
        Sub(s(Res.string.blankets_sub))
        PageTwin(state, MapLayer.ACTIVITY, 340.dp)
        for (sec in A350.sections) {
            val sleeping = snap.passengers.filter { it.occupied && !it.gone && it.activity == Activity.SLEEPING && it.seat.row in sec.rows }
            Panel(sectionName(sec), trailing = { Text(s(Res.string.blankets_sleeping, sleeping.size.toString()), color = CG.mute, fontSize = 13.sp) }) {
                if (sleeping.isEmpty()) Empty(s(Res.string.blankets_none))
                ChipRow {
                    for (p in sleeping.sortedBy { A350.seat(it.seat).x }) Box(
                        Modifier.clip(RoundedCornerShape(6.dp)).background(CG.bg).border(1.dp, if (p.doNotDisturb) CG.line else CG.sleep, RoundedCornerShape(6.dp))
                            .clickable { state.selected = p.seat }.padding(horizontal = 9.dp, vertical = 5.dp),
                    ) { Text(p.seat.toString() + if (p.doNotDisturb) " ⊘" else "", color = if (p.doNotDisturb) CG.mute else CG.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
        Sub(s(Res.string.blankets_note))
    }
}

// ------------------------------------------------------------------ crew devices

@Composable
fun FapPage(state: DemoState) {
    val snap = state.snapshot
    val air = CabinClimate.of(snap)
    val night = snap.phase == FlightPhase.CRUISE && snap.chapter.ordinal < Chapter.LANDING.ordinal
    PageColumn {
        Sub(s(Res.string.fap_sub))
        Tiles(3, 3, minTile = 220.dp) { i, m ->
            when (i) {
                0 -> Panel(s(Res.string.fap_status), m) {
                    KeyValue(s(Res.string.fap_phase), phaseText(snap.phase))
                    KeyValue(s(Res.string.fap_belt_sign), if (snap.beltSign) s(Res.string.on) else s(Res.string.off), if (snap.beltSign) CG.caut else CG.mute)
                    KeyValue(s(Res.string.fap_critical), if (snap.critical) s(Res.string.on) else s(Res.string.off), if (snap.critical) CG.cyan else CG.mute)
                    KeyValue(s(Res.string.fap_cabin_ready), snap.secure?.cabinReadyAtMs?.let { clock(it) } ?: "–", CG.ok)
                }
                1 -> Panel(s(Res.string.fap_lights), m) {
                    for (sec in A350.sections) KeyValue(sectionName(sec), if (night) s(Res.string.fap_night) else s(Res.string.fap_bright), if (night) CG.sleep else CG.ink)
                }
                else -> Panel(s(Res.string.page_climate), m) {
                    for (z in air.zones) KeyValue(zoneText(z.zone), "${z.temperatureC.formatDecimals(1)} °C · ${z.humidityPct}%")
                }
            }
        }
        Panel(s(Res.string.doors_title)) {
            Tiles(8, 8, minTile = 90.dp) { i, m ->
                val d = A350.doors[i]
                val armed = snap.doorsArmed[d.id] == true
                Column(m.clip(RoundedCornerShape(8.dp)).background(CG.panel2).border(1.dp, CG.line, RoundedCornerShape(8.dp)).padding(8.dp)) {
                    Text(d.id, color = CG.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(if (armed) s(Res.string.armed) else s(Res.string.disarmed), color = if (armed) CG.ok else CG.mute, fontSize = 12.sp)
                }
            }
        }
        Panel(s(Res.string.page_lavatories)) {
            Tiles(8, 8, minTile = 90.dp) { i, m ->
                val lv = snap.lavatories.sortedBy { it.id }[i]
                Column(m.clip(RoundedCornerShape(8.dp)).background(CG.panel2).border(1.dp, if (lv.occupied) CG.cyan else CG.line, RoundedCornerShape(8.dp)).padding(8.dp)) {
                    Text(lv.id.toString(), color = CG.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(if (lv.occupied) s(Res.string.lav_occupied) else s(Res.string.lav_vacant), color = if (lv.occupied) CG.cyan else CG.mute, fontSize = 12.sp)
                }
            }
        }
        Panel(s(Res.string.fap_crew)) {
            for (c in Crew.members) KeyValue("${c.id} · ${roleText(c.id)}", s(Res.string.fap_crew_line, snap.alerts.count { it.place.assignee == c.id }.toString(), (snap.equipment[c.id]?.size ?: 0).toString()))
        }
        if (snap.alerts.any { it.type == AlertType.DOOR_ARMED_AT_GATE }) Sub(s(Res.string.detail_door_armed), CG.warn)
    }
}
