package io.github.cabinguard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.core.alerts.AlertType
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.CabinClass
import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.demo.DemoSnapshot
import io.github.cabinguard.core.demo.PassengerView
import kotlin.math.abs

/** The seat colouring choices, in the preview's order. */
enum class MapLayer { PHONES, ACTIVITY, BELTS, CLIMATE, HYGIENE, ITEMS, EXITS }

private const val X0 = -2.6
private const val X1 = 52.4
private const val Y0 = -3.3
private const val Y1 = 3.3

/** Seat width across the cabin, metres. */
private fun seatWidth(c: CabinClass) = when (c) {
    CabinClass.BUSINESS -> 0.78
    CabinClass.PREMIUM -> 0.5
    CabinClass.ECONOMY -> 0.44
}

/**
 * Top-down twin of the cabin: every seat coloured by the chosen layer, lavatories, doors, crew, carts and, during an
 * evacuation, every person on the way to their door. Tap a seat to select it.
 */
@Composable
fun CabinMap(
    snap: DemoSnapshot,
    layer: MapLayer,
    selected: SeatId?,
    onSeat: (SeatId) -> Unit,
    modifier: Modifier = Modifier,
    highlightZone: String? = null,
) {
    val measurer = rememberTextMeasurer()
    val byId = snap.passengers.associateBy { it.seat }
    val alertSeats = snap.alerts.mapNotNull { a -> a.place.seat?.let { it to a.severity } }.toMap()
    val zoneSeats = highlightZone?.let { z -> Crew.zone(z).seats.map { it.id }.toSet() }
    val tap by rememberUpdatedState(onSeat)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val w = if (maxWidth < 720.dp) 720.dp else maxWidth
        Box(Modifier.horizontalScroll(rememberScrollState())) {
        Canvas(
            Modifier
                .width(w)
                .aspectRatio(((X1 - X0) / ((Y1 - Y0) * 1.75)).toFloat())
                .pointerInput(Unit) {
                    detectTapGestures { o ->
                        val sx = size.width / (X1 - X0)
                        val sy = size.height / (Y1 - Y0)
                        val x = o.x / sx + X0
                        val y = o.y / sy + Y0
                        val hit = A350.seats.minByOrNull { abs(it.x - x) + abs(it.y - y) * 1.4 }
                        if (hit != null && abs(hit.x - x) < 0.8 && abs(hit.y - y) < 0.5) tap(hit.id)
                    }
                },
        ) {
            val sx = size.width / (X1 - X0).toFloat()
            val sy = size.height / (Y1 - Y0).toFloat()
            fun px(x: Double) = ((x - X0) * sx).toFloat()
            fun py(y: Double) = ((y - Y0) * sy).toFloat()

            // fuselage
            drawRoundRect(Color(0xFF0C1219), Offset(px(-1.6), py(-2.95)), Size(px(51.4) - px(-1.6), py(2.95) - py(-2.95)), CornerRadius(40f, 40f))
            drawRoundRect(CG.line, Offset(px(-1.6), py(-2.95)), Size(px(51.4) - px(-1.6), py(2.95) - py(-2.95)), CornerRadius(40f, 40f), style = Stroke(1.5f))
            // galleys
            for ((gx, gw) in listOf(1.0 to 1.15, 16.35 to 1.0, 49.55 to 1.0)) drawRect(Color(0xFF1A2330), Offset(px(gx), py(-1.25)), Size(gw.toFloat() * sx, 2.5f * sy))
            // lavatories
            for (l in snap.lavatories) {
                val lav = A350.lavatory(l.id)
                val c = when {
                    l.still -> CG.warn
                    l.occupied && snap.beltSign -> CG.caut
                    l.occupied -> CG.call
                    else -> Color(0xFF1E2835)
                }
                drawRoundRect(c.copy(alpha = if (l.occupied) 0.7f else 1f), Offset(px(lav.x - 0.5), py(lav.y - 0.45)), Size(1.0f * sx, 0.9f * sy), CornerRadius(4f, 4f))
                text(measurer, "${l.id}", px(lav.x) - 4, py(lav.y) - 7, CG.ink, 10)
            }
            // doors
            val blocked = snap.evacuation?.blocked.orEmpty()
            for (d in A350.doors) {
                val armed = snap.doorsArmed[d.id] == true
                val c = when {
                    d.id in blocked -> CG.warn
                    snap.evacuation != null -> CG.door(d.id)
                    armed -> CG.cyan
                    else -> CG.dim
                }
                val y = if (d.y < 0) py(-3.05) else py(2.85)
                drawRect(c, Offset(px(d.x - 0.5), y), Size(1.0f * sx, 0.2f * sy))
                text(measurer, d.id, px(d.x) - 8, if (d.y < 0) y + 6 else y - 18, c, 10)
            }
            // seats
            for (seat in A350.seats) {
                val p = byId[seat.id]
                val c = seatColor(p, layer, snap)
                val sw = seatWidth(seat.cabinClass)
                val dim = zoneSeats != null && seat.id !in zoneSeats
                val tl = Offset(px(seat.x - seat.cabinClass.depth * 0.42), py(seat.y - sw * 0.45))
                val sz = Size((seat.cabinClass.depth * 0.84 * sx).toFloat(), (sw * 0.9 * sy).toFloat())
                drawRoundRect(if (dim) c.copy(alpha = 0.25f) else c, tl, sz, CornerRadius(3f, 3f))
                val sev = alertSeats[seat.id]
                if (sev != null) drawRoundRect(CG.severity(sev), tl - Offset(2f, 2f), Size(sz.width + 4, sz.height + 4), CornerRadius(4f, 4f), style = Stroke(2.5f))
                if (p?.assist != null && layer == MapLayer.EXITS) drawRoundRect(CG.cyan, tl, sz, CornerRadius(3f, 3f), style = Stroke(2f))
                if (seat.id == selected) drawRoundRect(CG.ink, tl - Offset(3f, 3f), Size(sz.width + 6, sz.height + 6), CornerRadius(4f, 4f), style = Stroke(2f))
            }
            // carts
            for (c in snap.carts) if (c.inAisle) {
                drawRect(if (c.braked) CG.caut else CG.mute, Offset(px(c.x - 0.35), py(c.y - 0.2)), Size(0.7f * sx, 0.4f * sy))
            }
            // crew
            if (snap.evacuation == null) for (m in snap.crew) {
                drawCircle(if (m.seated) CG.ok else CG.ink, 5f, Offset(px(m.x), py(m.y)))
                text(measurer, m.id, px(m.x) + 6, py(m.y) - 6, CG.ink, 9)
            }
            // evacuation
            snap.evacuation?.let { ev ->
                for (e in ev.people) if (!e.out) drawCircle(CG.door(e.door), 3.2f, Offset(px(e.x), py(e.y)))
                for (d in A350.doors) {
                    val n = ev.perDoor[d.id] ?: 0
                    if (n > 0) text(measurer, "$n", px(d.x) + 10, if (d.y < 0) py(-3.05) + 6 else py(2.85) - 18, CG.door(d.id), 10)
                }
            }
        }
        }
    }
}

private fun seatColor(p: PassengerView?, layer: MapLayer, snap: DemoSnapshot): Color {
    if (p == null || p.gone) return Color(0xFF1C2430)
    if (snap.evacuation != null) return Color(0xFF1C2430)
    return when (layer) {
        MapLayer.PHONES -> when {
            p.thermal != null -> CG.severity(p.thermal)
            !p.sharing -> Color(0xFF1E2632)
            else -> CG.share
        }
        MapLayer.BELTS -> when {
            !p.occupied -> CG.dim
            !p.buckled && snap.beltSign -> CG.caut
            !p.buckled -> Color(0xFF2E5E48)
            else -> CG.ok
        }
        MapLayer.ACTIVITY -> CG.activity(p.activity)
        MapLayer.CLIMATE -> CG.zone(A350.zoneOf(p.seat))
        MapLayer.HYGIENE -> if (p.unwell) CG.warn else if (p.occupied) CG.share else Color(0xFF1E2632)
        MapLayer.ITEMS -> if (snap.left.any { it.owner == p.seat }) CG.caut else if (p.occupied) CG.share else Color(0xFF1E2632)
        MapLayer.EXITS -> CG.door(A350.nearestDoor(p.seat).id).copy(alpha = 0.75f)
    }.let { if (p.help != null) CG.warn else it }
}

private fun DrawScope.text(m: androidx.compose.ui.text.TextMeasurer, t: String, x: Float, y: Float, c: Color, size: Int) {
    drawText(m, t, topLeft = Offset(x, y), style = TextStyle(color = c, fontSize = size.sp, fontWeight = FontWeight.Bold))
}

/** True when an alert concerns this seat. */
fun DemoSnapshot.hasAlertAt(seat: SeatId, type: AlertType? = null): Boolean = alerts.any { it.place.seat == seat && (type == null || it.type == type) }
