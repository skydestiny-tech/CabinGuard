package io.github.cabinguard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.DemoState
import io.github.cabinguard.Page
import io.github.cabinguard.core.alerts.AlertType
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.climate.CabinClimate
import io.github.cabinguard.core.demo.FlightPhase
import io.github.cabinguard.core.util.formatDecimals
import io.github.cabinguard.core.flight.FlightModel
import io.github.cabinguard.core.flight.GearState
import kotlin.math.roundToInt
import io.github.cabinguard.resources.*

/* The two overview cards the preview has below the seat belts: cabin climate and aircraft systems. */

@Composable
fun ClimateOverview(state: DemoState, go: (Page) -> Unit) {
    val snap = state.snapshot
    val air = CabinClimate.of(snap)
    val avgRh = air.zones.map { it.humidityPct }.average().toInt()
    Panel(s(Res.string.page_climate)) {
        Sub(s(Res.string.climate_overview_sub))
        ChipRow {
            ActionButton(s(Res.string.show_on_twin), { state.layer = MapLayer.CLIMATE }, CG.cyan)
            Text(s(Res.string.details), color = CG.cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { go(Page.CLIMATE) }.padding(6.dp))
        }
        Tiles(4, 4, minTile = 170.dp) { i, m ->
            if (i < 3) {
                val z = air.zones[i]
                val ok = z.comfortable
                TopEdgeCard(if (ok) CG.ok else CG.caut, m) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(zoneText(z.zone), color = CG.mute, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Pill(if (ok) s(Res.string.climate_ok) else s(Res.string.climate_check), if (ok) CG.ok else CG.caut)
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(z.temperatureC.formatDecimals(1), color = CG.ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        val arrow = when (CabinClimate.trend(snap.nowMs, z.zone)) { 1 -> "↑"; -1 -> "↓"; else -> "→" }
                        Text(" °C $arrow", color = CG.mute, fontSize = 14.sp, modifier = Modifier.padding(bottom = 4.dp))
                    }
                    Text(s(Res.string.climate_rh_line, "${z.humidityPct}%"), color = CG.mute, fontSize = 12.sp)
                }
            } else {
                TopEdgeCard(CG.line, m) {
                    Text(s(Res.string.climate_cab_title), color = CG.mute, fontSize = 13.sp)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(thousands(air.cabinAltitudeFt), color = CG.ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Text(" " + s(Res.string.hud_ft), color = CG.mute, fontSize = 14.sp, modifier = Modifier.padding(bottom = 4.dp))
                    }
                    Text(s(Res.string.climate_cab_line, air.barometers.toString(), "$avgRh%"), color = CG.mute, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun AircraftSystems(state: DemoState) {
    val snap = state.snapshot
    Panel(s(Res.string.sys_title)) {
        Sub(s(Res.string.sys_sub))
        Tiles(3, 3, minTile = 260.dp) { i, m ->
            Column(
                m.clip(RoundedCornerShape(10.dp)).background(CG.panel2).border(1.dp, CG.line, RoundedCornerShape(10.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (i) {
                    0 -> AltitudeBox(state)
                    1 -> EnginesBox(snap)
                    else -> GearBox(state)
                }
            }
        }
    }
}

@Composable
private fun AltitudeBox(state: DemoState) {
    val snap = state.snapshot
    Text(s(Res.string.hud_altitude), color = CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Row(verticalAlignment = Alignment.Bottom) {
        Text(thousands(snap.altitudeFt), color = CG.ink, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text(" " + s(Res.string.hud_ft), color = CG.mute, fontSize = 14.sp, modifier = Modifier.padding(bottom = 5.dp))
    }
    val f = snap.flight
    val fl = if (snap.altitudeFt >= 18_000) "FL${(snap.altitudeFt + 50) / 100} · " else ""
    Text(fl + verticalText(snap) + " · " + phaseText(snap.phase), color = CG.mute, fontSize = 12.sp)
    // The numbers that move: vertical speed, speed, outside air and the cabin's pressure altitude change.
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SysFigure(s(Res.string.sys_vs), vsText(snap), if (FlightModel.isLevel(f.verticalSpeedFpm)) CG.ink else CG.cyan, Modifier.weight(1f))
        SysFigure(s(Res.string.sys_gs), s(Res.string.sys_kt, f.groundSpeedKt.roundToInt().toString()), CG.ink, Modifier.weight(1f))
        SysFigure(s(Res.string.sys_mach), f.mach?.let { "M" + it.formatDecimals(3).removePrefix("0") } ?: "–", CG.ink, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SysFigure(s(Res.string.sys_oat), f.outsideAirC.formatDecimals(1) + " °C", CG.ink, Modifier.weight(1f))
        SysFigure(s(Res.string.sys_cabin_alt), thousands(f.cabinAltitudeFt.roundToInt()) + " " + s(Res.string.hud_ft), CG.ink, Modifier.weight(1f))
        SysFigure(s(Res.string.sys_cabin_rate), s(Res.string.vs_rate, ((f.cabinRateFpm / 10).roundToInt() * 10).let { (if (it > 0) "+" else if (it < 0) "−" else "") + thousands(kotlin.math.abs(it)) }), CG.ink, Modifier.weight(1f))
    }
    val hist = state.altHistory.toList()
    val measurer = rememberTextMeasurer()
    val beltLine = s(Res.string.sys_belt_line)
    val ago = s(Res.string.sys_five_min)
    val now = s(Res.string.chart_now)
    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        val left = 34f * density; val bottom = size.height - 18f * density; val top = 6f * density
        val w = size.width - left
        fun y(a: Int) = bottom - (a / 40_000f).coerceIn(0f, 1f) * (bottom - top)
        val label = TextStyle(color = CG.dim, fontSize = 10.sp)
        for (a in listOf(0, 10_000, 20_000, 39_000)) {
            drawLine(CG.line, Offset(left, y(a)), Offset(size.width, y(a)), 1f * density, pathEffect = if (a == 10_000) PathEffect.dashPathEffect(floatArrayOf(4f * density, 4f * density)) else null)
            drawText(measurer, if (a == 0) "0" else "${a / 1000}k", topLeft = Offset(0f, y(a) - 7f * density), style = label)
        }
        drawText(measurer, beltLine, topLeft = Offset(left + 6f * density, y(10_000) - 16f * density), style = TextStyle(color = CG.caut, fontSize = 10.sp))
        drawText(measurer, ago, topLeft = Offset(left, bottom + 3f * density), style = label)
        val nowW = measurer.measure(now, style = label).size.width
        drawText(measurer, now, topLeft = Offset(size.width - nowW, bottom + 3f * density), style = label)
        if (hist.isNotEmpty()) {
            val t1 = state.snapshot.nowMs
            var prev: Offset? = null
            for ((t, a) in hist) {
                val x = left + w * (1f - ((t1 - t) / 300_000f).coerceIn(0f, 1f))
                val o = Offset(x, y(a))
                // area under the profile, then the line
                drawLine(CG.cyan.copy(alpha = 0.12f), Offset(x, bottom), o, 3f * density)
                prev?.let { drawLine(CG.cyan, it, o, 2f * density) }
                prev = o
            }
            prev?.let { drawCircle(CG.cyan, 3.5f * density, it) }
        }
    }
}

@Composable
private fun EnginesBox(snap: io.github.cabinguard.core.demo.DemoSnapshot) {
    val phase = snap.phase
    val reverse = snap.flight.reverseThrust
    Text(s(Res.string.sys_engines), color = CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (e in 1..2) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            val n1 = snap.flight.n1.getOrElse(e - 1) { 0.0 }
            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxWidth().height(120.dp)) {
                    val d = minOf(size.width, size.height) - 12f * density
                    val tl = Offset((size.width - d) / 2, (size.height - d) / 2 + 6f * density)
                    val stroke = Stroke(width = 9f * density, cap = StrokeCap.Round)
                    drawArc(CG.line, 150f, 240f, false, tl, Size(d, d), style = stroke)
                    drawArc(if (reverse) CG.caut else CG.ok, 150f, 240f * (n1 / 110.0).toFloat().coerceIn(0f, 1f), false, tl, Size(d, d), style = stroke)
                    val c = Offset(tl.x + d / 2, tl.y + d / 2)
                    val ang = (150.0 + 240.0 * (n1 / 110.0).coerceIn(0.0, 1.0)) * kotlin.math.PI / 180.0
                    drawLine(CG.ink, c, Offset(c.x + (d * 0.36f) * kotlin.math.cos(ang).toFloat(), c.y + (d * 0.36f) * kotlin.math.sin(ang).toFloat()), 2.5f * density, cap = StrokeCap.Round)
                    drawCircle(CG.ink, 3f * density, c)
                }
                Column(Modifier.padding(top = 46.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(n1.formatDecimals(1), color = CG.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text(s(Res.string.sys_engine_n1, e.toString(), "%"), color = CG.mute, fontSize = 11.sp)
        }
    }
    Text(if (reverse) s(Res.string.sys_reverse) else s(Res.string.sys_thrust, phaseText(phase)), color = CG.mute, fontSize = 12.sp)
}

@Composable
private fun GearBox(state: DemoState) {
    val snap = state.snapshot
    val gear = snap.flight.gear
    val down = gear == GearState.DOWN
    val moving = gear == GearState.TRANSIT
    Text(s(Res.string.hud_gear), color = CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (g in listOf(Res.string.sys_gear_nose, Res.string.sys_gear_left, Res.string.sys_gear_right)) Column(
            Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (down) CG.ok.copy(alpha = 0.12f) else if (moving) CG.caut.copy(alpha = 0.12f) else CG.bg)
                .border(1.dp, if (down) CG.ok else if (moving) CG.caut else CG.line, RoundedCornerShape(8.dp)).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(s(g), color = CG.mute, fontSize = 11.sp, maxLines = 1)
            Text(if (down) s(Res.string.sys_gear_down) else if (moving) s(Res.string.sys_gear_transit) else s(Res.string.sys_gear_up), color = if (down) CG.ok else if (moving) CG.caut else CG.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
    Text(if (down) s(Res.string.sys_gear_down_locked) else if (moving) s(Res.string.sys_gear_transit_sub) else s(Res.string.sys_gear_up_locked), color = CG.mute, fontSize = 12.sp)
    // The landing checks the preview runs on descent.
    val landing = snap.phase == FlightPhase.DESCENT || snap.phase == FlightPhase.APPROACH
    val pax = snap.passengers.filter { !it.gone }
    val reclined = pax.count { it.reclined }; val trays = pax.count { it.trayDown }
    val open = pax.count { it.occupied && !it.buckled }; val away = pax.count { !it.occupied }
    val lavs = snap.lavatories.count { it.occupied }
    val bins = snap.alerts.count { it.type == AlertType.BIN_OPEN }
    val checks = listOf(
        s(Res.string.chk_belt_sign) to snap.beltSign,
        (if (bins == 0) s(Res.string.chk_bins_ok) else s(Res.string.chk_bins, bins.toString())) to (bins == 0),
        (if (reclined + trays == 0) s(Res.string.chk_upright_ok) else s(Res.string.chk_upright, reclined.toString(), trays.toString())) to (reclined == 0 && trays == 0),
        s(Res.string.chk_seated, open.toString(), away.toString()) to (snap.beltSign && open == 0 && away == 0),
        s(Res.string.chk_lavs, lavs.toString()) to (lavs == 0),
        s(Res.string.chk_warnings) to snap.alerts.none { it.severity == Severity.WARNING },
        s(Res.string.chk_service) to snap.carts.none { it.inAisle },
        s(Res.string.chk_gear) to down,
    )
    val ready = landing && checks.all { it.second }
    Text(if (ready) s(Res.string.chk_ready) else s(Res.string.chk_title), color = if (ready) CG.ok else CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
    for ((k, ok) in checks) Row(verticalAlignment = Alignment.Top) {
        Text(k, color = CG.ink, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
        Text(
            if (ok) s(Res.string.chk_ok) else if (landing) s(Res.string.chk_pending) else "–",
            color = if (ok) CG.ok else if (landing) CG.caut else CG.dim, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun SysFigure(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = CG.dim, fontSize = 11.sp, maxLines = 1)
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
