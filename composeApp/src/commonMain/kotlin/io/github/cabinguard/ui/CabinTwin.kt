package io.github.cabinguard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.CabinClass
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.demo.DemoSnapshot
import io.github.cabinguard.core.twin.Beam
import io.github.cabinguard.core.twin.Disc
import io.github.cabinguard.core.twin.Label
import io.github.cabinguard.core.twin.Polygon
import io.github.cabinguard.core.twin.Polyline
import io.github.cabinguard.core.twin.Rgba
import io.github.cabinguard.core.twin.TwinFrame
import io.github.cabinguard.core.twin.TwinLabels
import io.github.cabinguard.core.twin.TwinLayer
import io.github.cabinguard.core.twin.TwinRenderer
import io.github.cabinguard.resources.*

/**
 * The 3D cabin twin. The shared module projects the scene into flat primitives; this composable only paints them,
 * keeps the animation clock and turns drags, pinches and taps into camera moves and seat selection.
 */
@Composable
fun CabinTwin(
    snap: DemoSnapshot,
    layer: MapLayer,
    selected: SeatId?,
    onSeat: (SeatId?) -> Unit,
    renderer: TwinRenderer,
    modifier: Modifier = Modifier,
    showPeople: Boolean = true,
) {
    val classNames = CabinClass.entries.associateWith { cabinClassText(it) }
    val lavNames = A350.lavatories.associate { it.id to s(Res.string.place_lav, it.id.toString()) }
    val labels = remember(classNames, lavNames) { TwinLabels({ classNames.getValue(it) }, { lavNames[it] ?: "LAV $it" }) }
    val family = MaterialTheme.typography.bodyLarge.fontFamily
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val holder = remember { TwinHolder() }
    val tap by rememberUpdatedState(onSeat)
    var frameMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) frameMs = withFrameMillis { it }
    }
    Canvas(
        modifier
            .clipToBounds()
            .pointerInput(renderer) {
                detectTransformGestures { _, pan, zoom, _ ->
                    renderer.camera.drag(pan.x / density, pan.y / density)
                    if (zoom != 1f) renderer.camera.zoomBy(zoom.toDouble())
                }
            }
            .pointerInput(renderer) {
                detectTapGestures { o -> tap(holder.frame?.seatAt(o.x / density, o.y / density, 26f)) }
            },
    ) {
        val now = frameMs
        val dt = if (holder.lastMs == 0L) 0.0 else ((now - holder.lastMs) / 1000.0).coerceIn(0.0, 0.25)
        holder.lastMs = now
        holder.track(dt)
        val d = density
        val f = renderer.frame(snap, size.width / d, size.height / d, now / 1000.0, dt, layer.twin(), selected, labels, holder.lowDetail, showPeople)
        holder.frame = f
        paint(f, d, measurer, holder, family)
    }
}

fun MapLayer.twin(): TwinLayer = when (this) {
    MapLayer.PHONES -> TwinLayer.PHONES
    MapLayer.BELTS -> TwinLayer.BELTS
    MapLayer.ACTIVITY -> TwinLayer.ACTIVITY
    MapLayer.CLIMATE -> TwinLayer.CLIMATE
    MapLayer.HYGIENE -> TwinLayer.HYGIENE
    MapLayer.ITEMS -> TwinLayer.ITEMS
    MapLayer.EXITS -> TwinLayer.EXITS
}

/** Per-twin state that is not UI state: the last frame for taps, a reusable path, measured labels, frame timing. */
private class TwinHolder {
    var frame: TwinFrame? = null
    var lastMs = 0L
    val path = Path()
    val texts = HashMap<String, TextLayoutResult>()
    var lowDetail = false
    private var frames = 0
    private var avg = 0.0

    /** Drops the fine detail (arms, armrests, screens) for good when frames stay slow. */
    fun track(dt: Double) {
        if (dt <= 0.0) return
        frames++
        avg = if (frames < 30) dt else avg * 0.95 + dt * 0.05
        if (frames > 90 && avg > 0.045) lowDetail = true
    }
}

private fun Rgba.color() = Color(r, g, b, (a * 255).toInt().coerceIn(0, 255))

private fun DrawScope.paint(f: TwinFrame, d: Float, m: TextMeasurer, h: TwinHolder, family: FontFamily?) {
    val path = h.path
    scale(d, d, Offset.Zero) {
        for (p in f.prims) when (p) {
            is Polygon -> {
                path.reset()
                path.moveTo(p.xy[0], p.xy[1])
                var i = 2
                while (i < p.xy.size) { path.lineTo(p.xy[i], p.xy[i + 1]); i += 2 }
                path.close()
                p.fill?.let { drawPath(path, it.color()) }
                p.stroke?.let { drawPath(path, it.color(), style = Stroke(p.width, join = StrokeJoin.Round)) }
            }
            is Polyline -> {
                path.reset()
                path.moveTo(p.xy[0], p.xy[1])
                var i = 2
                while (i < p.xy.size) { path.lineTo(p.xy[i], p.xy[i + 1]); i += 2 }
                drawPath(path, p.color.color(), style = Stroke(p.width, cap = if (p.round) StrokeCap.Round else StrokeCap.Butt, join = StrokeJoin.Round))
            }
            is Disc -> drawCircle(p.fill.color(), p.r, Offset(p.x, p.y))
            is Beam -> {
                val c = p.color.color()
                drawLine(Brush.linearGradient(listOf(c, c.copy(alpha = 0f)), Offset(p.x0, p.y0), Offset(p.x1, p.y1)), Offset(p.x0, p.y0), Offset(p.x1, p.y1), p.width, StrokeCap.Round)
            }
            is Label -> Unit
        }
    }
    // Labels outside the scale: text sizes are already in sp.
    if (h.texts.size > 400) h.texts.clear()
    for (p in f.prims) if (p is Label) {
        val key = "${p.text}|${p.size}|${p.color}"
        val lay = h.texts.getOrPut(key) {
            m.measure(p.text, TextStyle(color = p.color.color(), fontSize = p.size.sp, fontWeight = FontWeight.Bold, fontFamily = family, shadow = Shadow(Color(0xE6090C11), Offset.Zero, 6f)))
        }
        drawText(lay, topLeft = Offset(p.x * d - lay.size.width / 2f, p.y * d - lay.size.height / 2f))
    }
}
