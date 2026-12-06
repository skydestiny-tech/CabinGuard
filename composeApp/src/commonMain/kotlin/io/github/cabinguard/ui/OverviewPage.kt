package io.github.cabinguard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cabinguard.DemoState
import io.github.cabinguard.Page
import io.github.cabinguard.core.alerts.Alert
import io.github.cabinguard.core.alerts.AlertStatus
import io.github.cabinguard.core.alerts.LogEvent
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.CabinSection
import io.github.cabinguard.core.cabin.CabinZone
import io.github.cabinguard.core.climate.CabinClimate
import io.github.cabinguard.core.demo.Chapter
import io.github.cabinguard.core.demo.DemoSnapshot
import io.github.cabinguard.core.demo.FlightPhase
import io.github.cabinguard.core.demo.HelpKind
import io.github.cabinguard.core.evacuation.Scenario
import io.github.cabinguard.core.sensing.Activity
import io.github.cabinguard.core.sensing.TurbulenceLevel
import io.github.cabinguard.core.twin.TwinView
import io.github.cabinguard.core.util.formatDecimals
import kotlin.math.roundToInt
import kotlin.math.abs
import io.github.cabinguard.core.flight.GearState
import io.github.cabinguard.core.flight.FlightModel
import io.github.cabinguard.core.util.formatMinSec
import io.github.cabinguard.resources.*

/** The purser's overview, laid out as in the web preview. */
@Composable
fun OverviewPage(state: DemoState, go: (Page) -> Unit) {
    PageColumn {
        if (!state.introHidden) Intro(state) { state.introHidden = true }
        TwinPanel(state)
        KpiRow(state)
        ActivityPanel(state)
        Columns(listOf(1.0f, 1.0f, 0.9f)) { i, m ->
            when (i) {
                0 -> AlertQueue(state, m)
                1 -> TurbulenceChart(state, m)
                else -> SimulationPanel(state, m)
            }
        }
        LavatoryStrip(state, go)
        BeltsPanel(state)
        ClimateOverview(state, go)
        AircraftSystems(state)
        Columns(listOf(1.6f, 1.0f)) { i, m ->
            if (i == 0) EventLog(state, m)
            else Column(m, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                state.selected?.let { SeatPanel(state, it) }
                CoveragePanel(state)
            }
        }
        Sub(s(Res.string.footer_note), CG.dim)
    }
}

/** Side by side when there is room, one under the other on a phone. */
@Composable
fun Columns(weights: List<Float>, minWidth: Dp = 900.dp, item: @Composable (Int, Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= minWidth) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                weights.forEachIndexed { i, w -> item(i, Modifier.weight(w)) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                weights.indices.forEach { item(it, Modifier.fillMaxWidth()) }
            }
        }
    }
}

/** Tiles of a set width that wrap: [perRow] across on a wide screen, two across on a phone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Tiles(count: Int, perRow: Int, minTile: Dp = 150.dp, tile: @Composable (Int, Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 12.dp
        var across = perRow
        while (across > 1 && (maxWidth - gap * (across - 1)) / across < minTile) across--
        // 1 dp of slack: pixel rounding must never push the last tile of a row onto the next one
        val w = (maxWidth - gap * (across - 1) - 1.dp) / across
        // Row by row, every tile as tall as the tallest in its row, like the preview's CSS grid.
        // (So a tile must not hold a BoxWithConstraints: intrinsic sizes cannot measure through it.)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (start in 0 until count step across) {
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (i in start until minOf(count, start + across)) tile(i, Modifier.width(w).fillMaxHeight())
                }
            }
        }
    }
}

/** [Tiles] when they fit on one row; otherwise a single row that scrolls sideways. */
@Composable
fun SwipeOrTiles(count: Int, perRow: Int, minTile: Dp, swipeTile: Dp, tile: @Composable (Int, Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 12.dp
        if ((maxWidth - gap * (perRow - 1)) / perRow >= minTile) {
            val w = (maxWidth - gap * (perRow - 1) - 1.dp) / perRow
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) { for (i in 0 until count) tile(i, Modifier.width(w).fillMaxHeight()) }
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in 0 until count) tile(i, Modifier.width(swipeTile))
            }
        }
    }
}

@Composable
fun TopEdgeCard(color: Color, modifier: Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).background(CG.panel2).border(1.dp, CG.line, RoundedCornerShape(10.dp)),
    ) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(color))
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

// ------------------------------------------------------------------ intro

@Composable
private fun Intro(state: DemoState, hide: () -> Unit) {
    val plan = remember { runCatching { state.flight.planEvacuation(Scenario.RIGHT_SIDE_FIRE) }.getOrNull() }
    val nearest = plan?.results?.firstOrNull { it.strategy == io.github.cabinguard.core.evacuation.Strategy.NEAREST }
    val evacValue = if (plan != null && nearest != null) s(Res.string.intro_evac_value, formatMinSec(plan.ours.seconds), formatMinSec(nearest.seconds)) else "< 90 s"
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CG.card).border(1.dp, CG.line, RoundedCornerShape(10.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Columns(listOf(1.0f, 1.6f), minWidth = 1100.dp) { i, m ->
            if (i == 0) Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s(Res.string.intro_title), color = CG.ink, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
                Text(s(Res.string.intro_body), color = CG.mute, fontSize = 14.sp, lineHeight = 21.sp)
                Text(s(Res.string.intro_hide), color = CG.cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = hide).padding(vertical = 4.dp))
            } else Box(m) {
                val tiles = listOf(
                    Triple(CG.cyan, Res.string.intro_t1_k, Res.string.intro_t1_v) to (Res.string.intro_t1_d to Chapter.TURBULENCE),
                    Triple(CG.caut, Res.string.intro_t2_k, Res.string.intro_t2_v) to (Res.string.intro_t2_d to Chapter.LAVATORY),
                    Triple(CG.ok, Res.string.intro_t3_k, Res.string.intro_t3_v) to (Res.string.intro_t3_d to Chapter.DEPLANING),
                    Triple(CG.warn, Res.string.intro_t4_k, null) to (Res.string.intro_t4_d to Chapter.EVACUATION),
                )
                Tiles(4, 4, minTile = 150.dp) { i2, m2 ->
                    val (head, rest) = tiles[i2]
                    TopEdgeCard(head.first, m2) {
                        Text(s(head.second), color = CG.mute, fontSize = 12.sp)
                        Text(head.third?.let { s(it) } ?: evacValue, color = CG.ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(s(rest.first), color = CG.mute, fontSize = 13.sp, lineHeight = 19.sp)
                        ActionButton(s(Res.string.intro_watch), { state.act { jumpTo(rest.second) } }, CG.ink)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ twin

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TwinPanel(state: DemoState) {
    val snap = state.snapshot
    val cam = state.twin.camera
    var view by remember { mutableStateOf(cam.view) }
    var people by remember { mutableStateOf(true) }
    var spin by remember { mutableStateOf(cam.spinning) }
    val sharing = snap.passengers.count { it.sharing && !it.gone }
    val layer = if (snap.evacuation != null || snap.evacPlan != null) MapLayer.EXITS else state.layer
    var zoom by remember { mutableStateOf(cam.zoom.toFloat()) }
    Panel(null) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val boxW = maxWidth
            val narrow = boxW < 700.dp
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.padding(end = 12.dp)) {
                        Text(s(Res.string.twin_title), color = CG.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(s(Res.string.twin_subtitle, sharing.toString()), color = CG.mute, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                    Segmented(TwinView.entries.map { viewText(it) }, TwinView.entries.indexOf(view)) { i ->
                        view = TwinView.entries[i]; cam.setView(view); spin = cam.spinning; zoom = cam.zoom.toFloat(); state.selected = null
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(s(Res.string.twin_show), color = CG.mute, fontSize = 13.sp)
                        LayerMenu(layer) { state.layer = it }
                    }
                    ChoiceChip(s(Res.string.twin_people), people, { people = !people })
                    Row(
                        Modifier.clip(RoundedCornerShape(8.dp)).background(CG.panel2).border(1.dp, CG.line, RoundedCornerShape(8.dp)).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("−", color = CG.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { cam.zoomBy(1 / 1.25); zoom = cam.zoom.toFloat() }.padding(horizontal = 10.dp, vertical = 4.dp))
                        ZoomSlider(zoom, Modifier.width(if (narrow) 110.dp else 130.dp)) { zoom = it; cam.zoomTo(it.toDouble()) }
                        Text("+", color = CG.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { cam.zoomBy(1.25); zoom = cam.zoom.toFloat() }.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    ChoiceChip("● " + s(Res.string.twin_spin), spin, { cam.toggleSpin(); spin = cam.spinning })
                }
                SectionCards(state)
                val h = when {
                    boxW >= 1100.dp -> 600.dp
                    boxW >= 700.dp -> 500.dp
                    else -> 440.dp
                }
                Box(
                    Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(8.dp))
                        .background(Brush.radialGradient(listOf(Color(0xFF122033), Color(0xFF0B1119), Color(0xFF080B10)), radius = 900f)),
                ) {
                    CabinTwin(snap, layer, state.selected, { state.selected = if (state.selected == it) null else it }, state.twin, Modifier.fillMaxWidth().height(h), showPeople = people)
                    ZoneChips(snap, narrow, Modifier.align(Alignment.TopStart).padding(if (narrow) 8.dp else 12.dp))
                    // The preview keeps the flight data top right on a wide screen and bottom right on a phone, under the zone chips.
                    Hud(snap, narrow, Modifier.align(if (narrow) Alignment.BottomEnd else Alignment.TopEnd).padding(if (narrow) 8.dp else 12.dp))
                    if (!narrow) TourBar(snap, Modifier.align(Alignment.BottomStart).padding(12.dp).widthIn(max = 640.dp))
                }
                if (narrow) TourBar(snap, Modifier.fillMaxWidth())
                ChipRow {
                    Text(s(Res.string.jump_to), color = CG.mute, fontSize = 13.sp)
                    for (c in Chapter.entries) ChoiceChip(chapterText(c), c == snap.chapter, { state.act { jumpTo(c) } })
                }
                TwinLegend(layer)
            }
        }
    }
}

/** The preview's range input: a thin track and a round thumb, zoom 0.6× to 4×. Tap or drag. */
@Composable
private fun ZoomSlider(value: Float, modifier: Modifier, onChange: (Float) -> Unit) {
    val lo = 0.6f; val hi = 4f
    val widthPx = remember { FloatArray(1) { 1f } }
    fun at(x: Float) = (lo + (x / widthPx[0]).coerceIn(0f, 1f) * (hi - lo))
    Canvas(
        modifier.height(28.dp)
            .pointerInput(Unit) { detectTapGestures(onTap = { onChange(at(it.x)) }) }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume(); onChange(at(change.position.x)) } },
    ) {
        widthPx[0] = size.width
        val f = ((value - lo) / (hi - lo)).coerceIn(0f, 1f)
        val cy = size.height / 2
        val r = 7f * density
        drawLine(CG.line, Offset(r, cy), Offset(size.width - r, cy), 4f * density, cap = StrokeCap.Round)
        val x = r + f * (size.width - 2 * r)
        drawLine(CG.cyan, Offset(r, cy), Offset(x, cy), 4f * density, cap = StrokeCap.Round)
        drawCircle(CG.cyan, r, Offset(x, cy))
    }
}

/** The preview's "Show" select: a button with the current layer that opens the list. */
@Composable
private fun LayerMenu(layer: MapLayer, onSelect: (MapLayer) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).background(CG.panel2).border(1.dp, CG.line, RoundedCornerShape(8.dp))
                .clickable { open = true }.padding(horizontal = 12.dp, vertical = 7.dp).widthIn(min = 96.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(layerText(layer), color = CG.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
            Text("▼", color = CG.mute, fontSize = 10.sp)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.background(CG.panel2)) {
            for (l in MapLayer.entries) DropdownMenuItem(
                text = { Text(layerText(l), color = if (l == layer) CG.cyan else CG.ink, fontSize = 14.sp, fontWeight = if (l == layer) FontWeight.Bold else FontWeight.Normal) },
                onClick = { onSelect(l); open = false },
            )
        }
    }
}

@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(8.dp)).border(1.dp, CG.line, RoundedCornerShape(8.dp)).background(CG.panel2)) {
        options.forEachIndexed { i, o ->
            Box(
                Modifier.background(if (i == selected) CG.cyan.copy(alpha = 0.18f) else Color.Transparent).clickable { onSelect(i) }.padding(horizontal = 11.dp, vertical = 7.dp),
            ) {
                Text(o, color = if (i == selected) CG.ink else CG.mute, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
fun sectionName(sec: CabinSection): String = when (sec.key) {
    "J" -> s(Res.string.class_business)
    "W" -> s(Res.string.class_premium)
    "Y1" -> s(Res.string.section_y1)
    else -> s(Res.string.section_y2)
}

private fun sectionX(sec: CabinSection): Pair<Double, Double> {
    val xs = A350.seats.filter { it.id.row in sec.rows }.map { it.x }
    return (xs.minOrNull() ?: 0.0) - 0.8 to (xs.maxOrNull() ?: 0.0) + 0.8
}

@Composable
private fun SectionCards(state: DemoState) {
    val snap = state.snapshot
    val cam = state.twin.camera
    val all = listOf<CabinSection?>(null) + A350.sections
    Tiles(all.size, 5, minTile = 150.dp) { i, m ->
        val sec = all[i]
        val seats = if (sec == null) A350.seats else A350.seats.filter { it.id.row in sec.rows }
        val ids = seats.map { it.id }.toSet()
        val onBoard = snap.passengers.count { it.seat in ids && !it.gone }
        val alerts = snap.alerts.count { it.place.seat in ids }
        val focused = if (sec == null) !cam.focused else cam.focused && sectionX(sec).let { (a, b) -> cam.tx in a..b && cam.ty == 0.0 }
        Column(
            m.clip(RoundedCornerShape(8.dp)).background(if (focused) CG.cyan.copy(alpha = 0.08f) else CG.panel2)
                .border(1.dp, if (alerts > 0) CG.caut else if (focused) CG.cyan else CG.line, RoundedCornerShape(8.dp))
                .clickable { if (sec == null) cam.home() else sectionX(sec).let { (a, b) -> cam.flyToCabin(a, b) }; state.selected = null }
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(if (sec == null) s(Res.string.section_all) else sectionName(sec), color = CG.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (sec == null) Text(s(Res.string.section_all_sub), color = CG.mute, fontSize = 12.sp, lineHeight = 18.sp)
            else Text(s(Res.string.section_sub, seats.size.toString(), sec.cabinClass.configuration, sec.rows.first.toString(), sec.rows.last.toString()), color = CG.mute, fontSize = 12.sp)
            Row {
                Text(s(Res.string.section_on_board, onBoard.toString()), color = CG.mute, fontSize = 12.sp)
                if (alerts > 0) Text(" · " + s(Res.string.section_alerts, alerts.toString()), color = CG.caut, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ZoneChips(snap: DemoSnapshot, narrow: Boolean, modifier: Modifier) {
    val air = CabinClimate.of(snap).zones.associateBy { it.zone }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (narrow) 4.dp else 6.dp)) {
        for (z in CabinZone.entries) {
            val lvl = snap.turbulence.zones[z] ?: TurbulenceLevel.NONE
            val phones = snap.passengers.count { it.sharing && !it.gone && A350.zoneOf(it.seat) == z }
            val c = when (lvl) { TurbulenceLevel.NONE -> CG.ok; TurbulenceLevel.LIGHT -> CG.t1; TurbulenceLevel.MODERATE -> CG.t2; TurbulenceLevel.SEVERE -> CG.t3 }
            val fs = if (narrow) 11.sp else 12.sp
            Row(
                Modifier.clip(RoundedCornerShape(7.dp)).background(Color(0xE60F151D)).border(1.dp, CG.line, RoundedCornerShape(7.dp))
                    .padding(horizontal = if (narrow) 8.dp else 10.dp, vertical = if (narrow) 3.dp else 5.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (narrow) 7.dp else 10.dp),
            ) {
                Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(c))
                Text(zoneText(z), color = CG.ink, fontSize = fs, fontWeight = FontWeight.Bold, modifier = if (narrow) Modifier else Modifier.width(110.dp), maxLines = 1)
                Text(if (lvl == TurbulenceLevel.NONE) s(Res.string.turb_calm) else levelText(lvl), color = c, fontSize = fs, fontWeight = FontWeight.Bold)
                if (!narrow) air[z]?.let { Text("${it.temperatureC.formatDecimals(1)} °C", color = CG.ok, fontSize = fs, fontWeight = FontWeight.Bold) }
                Text(s(Res.string.zone_phones, phones.toString()), color = CG.mute, fontSize = fs)
            }
        }
    }
}

/** Level, climbing or descending from the avionics' vertical speed; on the ground once the wheels are down. */
@Composable
fun verticalText(snap: DemoSnapshot): String {
    val vs = snap.flight.verticalSpeedFpm
    return when {
        !snap.phase.airborne -> s(Res.string.vs_ground)
        FlightModel.isLevel(vs) -> s(Res.string.vs_level)
        vs < 0 -> s(Res.string.vs_descending)
        else -> s(Res.string.vs_climbing)
    }
}

/** Vertical speed as the instruments show it: signed, rounded to 10 ft/min. */
@Composable
fun vsText(snap: DemoSnapshot): String {
    val v = (snap.flight.verticalSpeedFpm / 10).roundToInt() * 10
    return s(Res.string.vs_rate, (if (v > 0) "+" else if (v < 0) "−" else "") + thousands(abs(v)))
}

/** Gear as three lamps: green down, amber travelling, grey up. */
fun gearLamps(g: GearState): Pair<String, Color> = when (g) {
    GearState.DOWN -> "■■■" to CG.ok
    GearState.TRANSIT -> "■■■" to CG.caut
    GearState.UP -> "□□□" to CG.mute
}

@Composable
private fun Hud(snap: DemoSnapshot, narrow: Boolean, modifier: Modifier) {
    val (lamps, lampColor) = gearLamps(snap.flight.gear)
    Column(
        modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xE60B1119)).border(1.dp, CG.line, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp).width(if (narrow) 150.dp else 200.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(s(Res.string.hud_altitude), color = CG.mute, fontSize = 12.sp)
            Text(thousands(snap.altitudeFt), color = CG.ink, fontSize = if (narrow) 18.sp else 24.sp, fontWeight = FontWeight.Bold)
            Text(s(Res.string.hud_ft), color = CG.mute, fontSize = 12.sp)
        }
        HudRow(if (snap.altitudeFt >= 18_000) "FL${(snap.altitudeFt + 50) / 100}" else "", if (FlightModel.isLevel(snap.flight.verticalSpeedFpm) || !snap.phase.airborne) verticalText(snap) else vsText(snap))
        HudRow(phaseText(snap.phase), s(Res.string.hud_gear) + " " + lamps, lampColor)
        HudRow("N1", snap.flight.n1.joinToString(" • ") { it.formatDecimals(1) })
    }
}

@Composable
private fun HudRow(a: String, b: String, bColor: Color = CG.ink) {
    Row(Modifier.fillMaxWidth()) {
        Text(a, color = CG.mute, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1)
        Text(b, color = bColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

fun thousands(n: Int): String {
    val s = n.toString()
    val sb = StringBuilder()
    for ((i, c) in s.withIndex()) { if (i > 0 && (s.length - i) % 3 == 0) sb.append(','); sb.append(c) }
    return sb.toString()
}

@Composable
private fun TourBar(snap: DemoSnapshot, modifier: Modifier) {
    val ch = snap.chapter
    val next = Chapter.entries.getOrNull(ch.ordinal + 1)?.startS ?: (ch.startS + 115)
    val p = ((snap.nowMs / 1000.0 - ch.startS) / (next - ch.startS)).coerceIn(0.0, 1.0).toFloat()
    Column(
        modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xF00F151D)).border(1.dp, CG.line, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Pill(s(Res.string.tour_label), CG.cyan)
            Text(captionText(snap.caption), color = CG.ink, fontSize = 14.sp, lineHeight = 20.sp)
        }
        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(CG.line)) {
            Box(Modifier.fillMaxWidth(p).height(3.dp).background(CG.cyan))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TwinLegend(layer: MapLayer) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (layer) {
            MapLayer.PHONES -> {
                LegendDot(Color(0xFF1E2632), s(Res.string.legend_not_shared)); LegendDot(CG.share, s(Res.string.legend_sharing))
            }
            MapLayer.BELTS -> {
                LegendDot(Color(0xFF269660), s(Res.string.legend_fastened)); LegendDot(Color(0xFFC4922C), s(Res.string.legend_open)); LegendDot(Color(0xFF404E64), s(Res.string.legend_away))
            }
            MapLayer.ACTIVITY -> for (a in Activity.entries) LegendDot(CG.activity(a), activityText(a))
            MapLayer.CLIMATE -> {
                LegendDot(Color(0xFF4078DC), s(Res.string.legend_cool)); LegendDot(Color(0xFF268C80), s(Res.string.climate_ok)); LegendDot(CG.caut, s(Res.string.legend_warm))
            }
            MapLayer.HYGIENE -> {
                LegendDot(CG.warn, s(Res.string.legend_unwell)); LegendDot(CG.caut, s(Res.string.legend_contact))
            }
            MapLayer.ITEMS -> LegendDot(CG.caut, s(Res.string.legend_item_left))
            MapLayer.EXITS -> for (d in A350.doors) LegendDot(CG.door(d.id), d.id)
        }
        LegendDot(CG.caut, s(Res.string.sev_caution)); LegendDot(CG.warn, s(Res.string.sev_warning)); LegendDot(CG.call, s(Res.string.legend_call))
        LegendDot(CG.t1, s(Res.string.turb_light)); LegendDot(CG.t2, s(Res.string.turb_moderate)); LegendDot(CG.t3, s(Res.string.legend_severe))
        LegendDot(Color(0xFF56657A), s(Res.string.legend_lav_vacant)); LegendDot(CG.cyan, s(Res.string.legend_lav_occupied)); LegendDot(CG.ok, s(Res.string.legend_door))
        LegendDot(Color(0xFFC4CEDC), s(Res.string.legend_cart))
    }
    Sub(s(Res.string.legend_crew))
    Sub(s(Res.string.twin_hint))
}

@Composable
private fun LegendDot(c: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(c))
        Text(text, color = CG.mute, fontSize = 12.sp)
    }
}

// ------------------------------------------------------------------ KPIs

@Composable
private fun KpiRow(state: DemoState) {
    val snap = state.snapshot
    val sharing = snap.passengers.count { it.sharing && !it.gone }
    val warnings = snap.alerts.count { it.severity == Severity.WARNING }
    val cautions = snap.alerts.count { it.severity == Severity.CAUTION }
    val lavOcc = snap.lavatories.count { it.occupied }
    val unlocked = snap.lavatories.count { it.occupied && !it.locked }
    val acked = snap.alerts.mapNotNull { a -> a.acknowledgedAtMs?.let { it - a.raisedAtMs } }
    Tiles(6, 6, minTile = 150.dp) { i, m ->
        when (i) {
            0 -> Kpi(m, s(Res.string.kpi_sensors), "$sharing", s(Res.string.kpi_sensors_sub, A350.seats.size.toString(), "${sharing * 100 / A350.seats.size}%"), CG.ink, sharing / A350.seats.size.toFloat())
            1 -> Kpi(m, s(Res.string.kpi_warnings), "$warnings", s(Res.string.kpi_warnings_sub), if (warnings > 0) CG.warn else CG.ink)
            2 -> Kpi(m, s(Res.string.kpi_cautions), "$cautions", s(Res.string.kpi_cautions_sub), if (cautions > 0) CG.caut else CG.ink)
            3 -> Kpi(m, s(Res.string.kpi_lavs), "$lavOcc / 8", if (unlocked > 0) s(Res.string.kpi_lavs_unlocked, unlocked.toString()) else s(Res.string.kpi_lavs_locked), CG.ink)
            4 -> Kpi(m, s(Res.string.kpi_ack), if (acked.isEmpty()) "–" else elapsed(acked.average().toLong()), if (acked.isEmpty()) s(Res.string.kpi_ack_none) else s(Res.string.kpi_ack_sub, acked.size.toString()), CG.ink)
            else -> Kpi(m, s(Res.string.hud_altitude), thousands(snap.altitudeFt) + " " + s(Res.string.hud_ft), phaseText(snap.phase) + " · " + verticalText(snap), CG.ink)
        }
    }
}

@Composable
private fun Kpi(m: Modifier, label: String, value: String, sub: String, color: Color, bar: Float? = null) {
    Column(
        m.clip(RoundedCornerShape(10.dp)).background(CG.card).border(1.dp, CG.line, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(value, color = color, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(sub, color = CG.dim, fontSize = 12.sp, lineHeight = 16.sp)
        if (bar != null) Bar(bar, CG.ok, Modifier.fillMaxWidth().padding(top = 6.dp))
    }
}

// ------------------------------------------------------------------ activity

@Composable
private fun ActivityPanel(state: DemoState) {
    val snap = state.snapshot
    val pax = snap.passengers.filter { !it.gone }
    val counts = Activity.entries.associateWith { a -> pax.count { (if (it.occupied) it.activity else Activity.AWAY) == a } }
    val max = (counts.values.maxOrNull() ?: 1).coerceAtLeast(1)
    Panel(s(Res.string.activity_title), trailing = {
        ActionButton(s(Res.string.show_on_twin), { state.layer = MapLayer.ACTIVITY }, CG.cyan)
    }) {
        Sub(s(Res.string.activity_sub))
        Columns(listOf(1f, 1.1f), minWidth = 860.dp) { i, m ->
            if (i == 0) Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (a in Activity.entries) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(activityText(a), color = CG.mute, fontSize = 13.sp, modifier = Modifier.width(88.dp), maxLines = 1)
                    Bar((counts[a] ?: 0) / max.toFloat(), CG.activity(a), Modifier.weight(1f))
                    Text("${counts[a] ?: 0}", color = CG.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp))
                }
            } else BoxWithConstraints(m) {
                val cols = listOf(Activity.WATCHING, Activity.SLEEPING, Activity.READING, Activity.EATING, Activity.LAPTOP)
                val heads = listOf(s(Res.string.table_on_board)) + cols.map { activityText(it) } + s(Res.string.table_other)
                val rows = A350.sections.map { sec ->
                    val ps = pax.filter { it.seat.row in sec.rows }
                    val occ = ps.filter { it.occupied }
                    val known = cols.map { c -> occ.count { it.activity == c } }
                    sectionName(sec) to (listOf("${ps.size}") + known.map { "$it" } + "${ps.size - known.sum()}")
                }
                if (maxWidth >= 560.dp) Column(Modifier.horizontalScroll(rememberScrollState())) {
                    TableRow(listOf(s(Res.string.table_cabin)) + heads, header = true)
                    for ((name, cells) in rows) TableRow(listOf(name) + cells)
                } else Column {
                    for ((name, cells) in rows) {
                        KeyValue(s(Res.string.table_cabin), name)
                        heads.forEachIndexed { i, h -> KeyValue(h, cells[i], CG.mute) }
                        Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(1.dp).background(CG.line))
                    }
                }
            }
        }
        val sleeping = counts[Activity.SLEEPING] ?: 0
        val dnd = pax.count { it.doNotDisturb }
        NoteRow(s(Res.string.activity_sleeping, sleeping.toString()), s(Res.string.activity_dnd, dnd.toString()), CG.cyan)
        NoteRow(s(Res.string.activity_recline), s(Res.string.activity_recline_v, pax.count { it.reclined }.toString(), pax.count { it.trayDown }.toString()))
        Sub(s(Res.string.activity_signals))
    }
}

@Composable
private fun TableRow(cells: List<String>, header: Boolean = false) {
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        cells.forEachIndexed { i, c ->
            Text(
                c, color = if (header) CG.mute else if (i == 0) CG.ink else CG.mute, fontSize = 13.sp, fontWeight = if (header || i == 0) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.width(if (i == 0) 110.dp else 64.dp), maxLines = 1,
            )
        }
    }
    Box(Modifier.width((110 + 64 * (cells.size - 1)).dp).height(1.dp).background(CG.line))
}

@Composable
private fun NoteRow(a: String, b: String, aColor: Color = CG.ink) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(CG.line))
    Columns(listOf(0.6f, 1.4f), minWidth = 600.dp) { i, m ->
        if (i == 0) Text(a, color = aColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = m)
        else Text(b, color = CG.mute, fontSize = 13.sp, modifier = m)
    }
}

// ------------------------------------------------------------------ alert queue, turbulence, simulation

@Composable
private fun AlertQueue(state: DemoState, modifier: Modifier) {
    val snap = state.snapshot
    Panel(s(Res.string.queue_title), modifier, trailing = { Text(s(Res.string.queue_open, snap.alerts.count { it.status == AlertStatus.OPEN }.toString()), color = CG.mute, fontSize = 13.sp) }) {
        if (snap.alerts.isEmpty()) Empty(s(Res.string.no_alerts))
        for (a in snap.alerts) QueueRow(state, a)
    }
}

@Composable
private fun QueueRow(state: DemoState, a: Alert) {
    val c = CG.severity(a.severity)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { locate(state, a) }.padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top,
    ) {
        Pill(severityText(a.severity), c, filled = true)
        Column(Modifier.weight(1f)) {
            Text(alertTitle(a.type), color = CG.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(placeText(a.place) + " · " + if (a.status == AlertStatus.OPEN) s(Res.string.queue_new) else s(Res.string.acknowledged), color = CG.mute, fontSize = 12.sp)
        }
        Text(elapsed(state.snapshot.nowMs - a.raisedAtMs), color = CG.mute, fontSize = 13.sp)
    }
}

/** Selects the alert's seat and flies the twin camera to it. */
fun locate(state: DemoState, a: Alert) {
    val pl = a.place
    val seat = pl.seat
    val cam = state.twin.camera
    when {
        seat != null -> { state.selected = seat; val st = A350.seat(seat); cam.flyTo(st.x, st.y) }
        pl.lavatory != null -> A350.lavatories.firstOrNull { it.id == pl.lavatory }?.let { cam.flyTo(it.x, it.y) }
        pl.door != null -> A350.doors.firstOrNull { it.id == pl.door }?.let { cam.flyTo(it.x, it.side.sign * 2.4) }
    }
}

@Composable
fun TurbulenceChart(state: DemoState, modifier: Modifier) {
    val snap = state.snapshot
    val hist = state.turbHistory.toList()
    Panel(s(Res.string.turb_chart_title), modifier, trailing = { Text(s(Res.string.turb_chart_sub), color = CG.mute, fontSize = 12.sp) }) {
        val zoneColors = mapOf(CabinZone.FORWARD to CG.t1, CabinZone.MID to CG.cyan, CabinZone.AFT to CG.t3)
        Canvas(Modifier.fillMaxWidth().height(220.dp)) {
            val w = size.width; val h = size.height
            val maxG = 0.8f
            fun y(g: Double) = (h - 18f) - (g.toFloat() / maxG).coerceIn(0f, 1f) * (h - 30f)
            for (g in listOf(0.0, 0.2, 0.5, 0.8)) drawLine(CG.line, Offset(28f, y(g)), Offset(w, y(g)), 1f)
            drawLine(CG.t2.copy(alpha = 0.6f), Offset(28f, y(0.2)), Offset(w, y(0.2)), 1.5f)
            drawLine(CG.t3.copy(alpha = 0.6f), Offset(28f, y(0.5)), Offset(w, y(0.5)), 1.5f)
            val now = snap.nowMs
            for ((z, c) in zoneColors) {
                var prev: Offset? = null
                for ((t, m) in hist) {
                    val x = 28f + (w - 28f) * (1f - ((now - t) / 120_000f).coerceIn(0f, 1f))
                    val o = Offset(x, y(m[z] ?: 0.0))
                    prev?.let { drawLine(c, it, o, 2f) }
                    prev = o
                }
            }
        }
        Row {
            Text("−120 s", color = CG.dim, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("−60 s", color = CG.dim, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(s(Res.string.chart_now), color = CG.dim, fontSize = 11.sp)
        }
        ChipRow {
            Text("0.2 g " + s(Res.string.turb_moderate), color = CG.t2, fontSize = 12.sp)
            Text("0.5 g " + s(Res.string.turb_severe), color = CG.t3, fontSize = 12.sp)
            for ((z, c) in zoneColors) Text("● " + zoneText(z), color = c, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SimulationPanel(state: DemoState, modifier: Modifier) {
    val sel = state.selected
    Panel(s(Res.string.sim_title), modifier, trailing = {
        Text(s(Res.string.demo_restart), color = CG.cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { state.act { jumpTo(Chapter.PHONE_HEAT) } })
    }) {
        Sub(s(Res.string.sim_chapters))
        Tiles(Chapter.entries.size, 2, minTile = 120.dp) { i, m ->
            val c = Chapter.entries[i]
            SimButton(chapterText(c), m, if (c == Chapter.EVACUATION) CG.warn else CG.cyan) { state.act { jumpTo(c) } }
        }
        Sub(s(Res.string.sim_selected))
        Tiles(2, 2, minTile = 120.dp) { i, m ->
            if (i == 0) SimButton(s(Res.string.sim_medical), m, CG.call, enabled = sel != null) { sel?.let { st -> state.act { requestHelp(st, HelpKind.MEDICAL) } } }
            else SimButton(s(Res.string.sim_call), m, CG.call, enabled = sel != null) { sel?.let { st -> state.act { requestHelp(st, HelpKind.OTHER) } } }
        }
        if (sel == null) Sub(s(Res.string.sim_pick_seat), CG.dim)
    }
}

@Composable
private fun SimButton(text: String, m: Modifier, dot: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        m.clip(RoundedCornerShape(8.dp)).background(CG.panel2).border(1.dp, CG.line, RoundedCornerShape(8.dp)).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(if (enabled) dot else CG.dim))
        Text(text, color = if (enabled) CG.ink else CG.dim, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp), maxLines = 1)
    }
}

// ------------------------------------------------------------------ lavatories

@Composable
fun LavatoryStrip(state: DemoState, go: ((Page) -> Unit)?) {
    val snap = state.snapshot
    Panel(s(Res.string.page_lavatories), trailing = {
        if (go != null) Text(s(Res.string.details), color = CG.cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { go(Page.LAVATORIES) })
    }) {
        Sub(s(Res.string.lav_sensing))
        Tiles(8, 8, minTile = 120.dp) { i, m -> LavCard(state, snap.lavatories.sortedBy { it.id }[i], m) }
    }
}

@Composable
fun LavCard(state: DemoState, lv: io.github.cabinguard.core.demo.LavatoryView, m: Modifier) {
    val snap = state.snapshot
    val lav = A350.lavatories.first { it.id == lv.id }
    val alert = snap.alerts.firstOrNull { it.place.lavatory == lv.id }
    val (text, c) = when {
        alert != null && alert.severity == Severity.WARNING -> s(Res.string.sev_warning) to CG.warn
        lv.still -> s(Res.string.lav_still) to CG.caut
        alert != null -> alertTitle(alert.type) to CG.caut
        lv.occupied && !lv.locked -> s(Res.string.lav_unlocked) to CG.cyan
        lv.occupied -> s(Res.string.lav_occupied) to CG.cyan
        else -> s(Res.string.lav_vacant) to CG.mute
    }
    val since = state.lavSince[lv.id]
    Column(
        m.clip(RoundedCornerShape(8.dp)).background(CG.panel2).border(1.dp, if (lv.occupied || alert != null) c else CG.line, RoundedCornerShape(8.dp))
            .clickable { state.twin.camera.flyTo(lav.x, lav.y) }.padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s(Res.string.place_lav, lv.id.toString()), color = CG.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
            Text(s(Res.string.lav_door_side, lav.door.toString(), if (lav.side.sign < 0) "L" else "R"), color = CG.mute, fontSize = 12.sp)
        }
        Text(text, color = c, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Canvas(Modifier.fillMaxWidth().height(18.dp)) {
            val n = 9
            val bw = size.width / (n * 1.6f)
            for (k in 0 until n) {
                val hgt = if (lv.occupied && !lv.still) size.height * (0.35f + 0.65f * ((k * 37 + (snap.nowMs / 400).toInt() * (k + 3)) % 10) / 10f) else if (lv.occupied) size.height * 0.25f else 2f
                drawRect(if (lv.occupied) c else CG.line, Offset(k * bw * 1.6f, size.height - hgt), androidx.compose.ui.geometry.Size(bw, hgt))
            }
        }
        Text(if (lv.occupied && since != null) elapsed(snap.nowMs - since) else "–", color = CG.mute, fontSize = 12.sp)
    }
}

// ------------------------------------------------------------------ seat belts

@Composable
private fun BeltsPanel(state: DemoState) {
    val snap = state.snapshot
    val pax = snap.passengers.filter { !it.gone }
    val seated = pax.filter { it.occupied }
    val buckled = seated.count { it.buckled }
    val open = seated.filter { !it.buckled }.sortedBy { A350.seat(it.seat).x }
    Panel(s(Res.string.belts_title), trailing = { ActionButton(s(Res.string.show_on_twin), { state.layer = MapLayer.BELTS }, CG.ok) }) {
        Sub(if (snap.beltSign) s(Res.string.belts_sign_on_note) else s(Res.string.belts_sign_off_note))
        Columns(listOf(1f, 1.2f, 1.6f), minWidth = 900.dp) { i, m ->
            Column(m.clip(RoundedCornerShape(8.dp)).background(CG.panel2).border(1.dp, CG.line, RoundedCornerShape(8.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (i) {
                    0 -> {
                        Text(s(Res.string.belts_share), color = CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        val pct = if (seated.isEmpty()) 0 else buckled * 100 / seated.size
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("$pct", color = CG.ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                            Text(" %", color = CG.mute, fontSize = 13.sp)
                        }
                        Text(s(Res.string.belts_detail, seated.size.toString(), pax.size.toString(), (pax.size - seated.size).toString(), (A350.seats.size - pax.size).toString()), color = CG.mute, fontSize = 12.sp, lineHeight = 17.sp)
                        Bar(pct / 100f, CG.ok, Modifier.fillMaxWidth())
                    }
                    1 -> {
                        Text(s(Res.string.belts_by_zone), color = CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        for (z in CabinZone.entries) {
                            val zs = seated.filter { A350.zoneOf(it.seat) == z }
                            val zb = zs.count { it.buckled }
                            val f = if (zs.isEmpty()) 0f else zb / zs.size.toFloat()
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.weight(1f).height(24.dp).clip(RoundedCornerShape(4.dp)).background(CG.bg)) {
                                    Box(Modifier.fillMaxWidth(f).height(24.dp).background(CG.share))
                                    Text("${zoneText(z)} · $zb / ${zs.size}", color = CG.ink, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1)
                                }
                                Text("${(f * 100).toInt()}%", color = CG.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(38.dp))
                            }
                        }
                    }
                    else -> {
                        Text(s(Res.string.belts_open_n, open.size.toString()), color = CG.mute, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        ChipRow {
                            for (p in open.take(24)) Box(
                                Modifier.clip(RoundedCornerShape(6.dp)).background(CG.bg).border(1.dp, if (snap.beltSign) CG.caut else CG.line, RoundedCornerShape(6.dp))
                                    .clickable { state.selected = p.seat; val st = A350.seat(p.seat); state.twin.camera.flyTo(st.x, st.y) }.padding(horizontal = 9.dp, vertical = 5.dp),
                            ) { Text(p.seat.toString(), color = if (snap.beltSign) CG.caut else CG.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            if (open.size > 24) Text("+${open.size - 24}", color = CG.mute, fontSize = 12.sp)
                        }
                        Sub(s(Res.string.belts_open_note))
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ event log, seat, coverage

@Composable
private fun EventLog(state: DemoState, modifier: Modifier) {
    val snap = state.snapshot
    var filter by remember { mutableStateOf(0) }
    val rows = snap.log.filter {
        when (filter) {
            1 -> it.alertType != null && it.place?.lavatory == null
            2 -> it.place?.lavatory != null
            else -> true
        }
    }.take(12)
    Panel(s(Res.string.log_title), modifier, trailing = {
        Segmented(listOf(s(Res.string.log_all), s(Res.string.log_alerts), s(Res.string.page_lavatories)), filter) { filter = it }
    }) {
        if (rows.isEmpty()) Empty(s(Res.string.nothing_yet))
        for (e in rows) {
            val lvl = when {
                e.event == LogEvent.ACKNOWLEDGED || e.event == LogEvent.RESOLVED -> s(Res.string.log_info) to CG.mute
                e.place?.lavatory != null && e.severity == Severity.CAUTION -> s(Res.string.log_lav) to CG.cyan
                else -> severityText(e.severity ?: Severity.CAUTION) to CG.severity(e.severity)
            }
            val title = e.alertType?.let { alertTitle(it) } ?: ""
            val what = when (e.event) {
                LogEvent.RAISED -> title
                LogEvent.ESCALATED -> s(Res.string.log_escalated, title)
                LogEvent.ACKNOWLEDGED -> s(Res.string.log_acked, title)
                LogEvent.RESOLVED -> s(Res.string.log_resolved, title)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(CG.line))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Text("T+" + elapsed(e.atMs), color = CG.mute, fontSize = 13.sp, modifier = Modifier.width(62.dp))
                Box(Modifier.width(52.dp)) { Pill(lvl.first, lvl.second, filled = lvl.second == CG.warn || lvl.second == CG.caut) }
                Column(Modifier.weight(1f)) {
                    Text(what, color = CG.ink, fontSize = 13.sp)
                    e.place?.let { Text(placeText(it), color = CG.mute, fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
private fun SeatPanel(state: DemoState, seat: io.github.cabinguard.core.cabin.SeatId) {
    val snap = state.snapshot
    val st = A350.seat(seat)
    val p = snap.passengers.firstOrNull { it.seat == seat }
    val zone = A350.zoneOf(st.x)
    Panel(s(Res.string.place_seat, seat.toString()), trailing = {
        Text(s(Res.string.close), color = CG.cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { state.selected = null; state.twin.camera.home() })
    }) {
        KeyValue(s(Res.string.seat_class), "${cabinClassText(st.cabinClass)}, ${st.cabinClass.configuration}")
        KeyValue(s(Res.string.seat_zone), zoneText(zone))
        KeyValue(s(Res.string.seat_door), A350.nearestDoor(seat).id)
        if (p == null || p.gone) {
            KeyValue(s(Res.string.seat_now), s(Res.string.seat_empty))
        } else {
            KeyValue(s(Res.string.seat_belt), if (!p.occupied) s(Res.string.legend_away) else if (p.buckled) s(Res.string.legend_fastened) else s(Res.string.legend_open), if (p.occupied && !p.buckled) CG.caut else CG.ok)
            KeyValue(s(Res.string.seat_activity), activityText(if (p.occupied) p.activity else Activity.AWAY), CG.activity(p.activity))
            KeyValue(s(Res.string.seat_recline), (if (p.reclined) s(Res.string.seat_reclined) else s(Res.string.seat_upright)) + " · " + if (p.trayDown) s(Res.string.seat_tray_down) else s(Res.string.seat_tray_up))
            KeyValue(s(Res.string.seat_sensing), if (p.sharing) s(Res.string.on) else s(Res.string.off), if (p.sharing) CG.ok else CG.dim)
            KeyValue(s(Res.string.this_phone_battery), p.temperatureC?.let { "${it.formatDecimals(1)} °C" } ?: "–", if ((p.temperatureC ?: 0.0) >= 40) CG.warn else CG.ink)
            val lvl = snap.turbulence.zones[zone] ?: TurbulenceLevel.NONE
            KeyValue(s(Res.string.seat_motion), if (lvl == TurbulenceLevel.NONE) s(Res.string.turb_calm) else levelText(lvl), if (lvl == TurbulenceLevel.NONE) CG.ok else CG.t2)
            Tiles(2, 2, minTile = 120.dp) { i, m ->
                if (i == 0) SimButton(if (p.sharing) s(Res.string.seat_stop_sharing) else s(Res.string.seat_start_sharing), m, CG.caut) { state.act { setSharing(seat, !p.sharing) } }
                else SimButton(s(Res.string.sim_call), m, CG.call) { state.act { requestHelp(seat, HelpKind.OTHER) } }
            }
        }
    }
}

@Composable
private fun CoveragePanel(state: DemoState) {
    val snap = state.snapshot
    Panel(s(Res.string.coverage_title)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            Column(Modifier.widthIn(min = 360.dp)) {
                CovRow(s(Res.string.coverage_area), s(Res.string.coverage_sensing), s(Res.string.coverage_units), s(Res.string.coverage_online), s(Res.string.coverage_alerts), header = true)
                for (cls in io.github.cabinguard.core.cabin.CabinClass.entries) {
                    val ids = A350.seats.filter { it.cabinClass == cls }.map { it.id }.toSet()
                    CovRow(cabinClassText(cls), s(Res.string.coverage_phones), "${ids.size}", "${snap.passengers.count { it.seat in ids && it.sharing && !it.gone }}", "${snap.alerts.count { it.place.seat in ids }}")
                }
                CovRow(s(Res.string.belts_title), s(Res.string.coverage_belts), "${A350.seats.size}", "${A350.seats.size}", "${snap.alerts.count { it.type == io.github.cabinguard.core.alerts.AlertType.BELTS_OPEN }}")
                CovRow(s(Res.string.page_lavatories), s(Res.string.coverage_lavs), "8", "8", "${snap.alerts.count { it.place.lavatory != null }}")
                CovRow(s(Res.string.coverage_zones), s(Res.string.coverage_consensus), "3", "3", "${snap.alerts.count { it.type == io.github.cabinguard.core.alerts.AlertType.TURBULENCE }}")
            }
        }
    }
}

@Composable
private fun CovRow(a: String, b: String, c: String, d: String, e: String, header: Boolean = false) {
    Row(Modifier.width(560.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        val col = if (header) CG.mute else CG.ink
        val w = if (header) FontWeight.Bold else FontWeight.Normal
        Text(a, color = col, fontSize = 13.sp, fontWeight = w, modifier = Modifier.width(130.dp))
        Text(b, color = CG.mute, fontSize = 12.sp, fontWeight = w, modifier = Modifier.width(220.dp))
        listOf(c, d, e).forEachIndexed { i, x ->
            Text(x, color = if (!header && i == 2 && x != "0") CG.caut else col, fontSize = 13.sp, fontWeight = if (header || (i == 2 && x != "0")) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.width(70.dp))
        }
    }
    Box(Modifier.width(560.dp).height(1.dp).background(CG.line))
}
