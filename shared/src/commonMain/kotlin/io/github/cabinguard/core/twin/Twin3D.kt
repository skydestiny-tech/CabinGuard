package io.github.cabinguard.core.twin

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/*
 * A small perspective renderer for the cabin twin, in plain Kotlin.
 *
 * It projects the cabin into screen pixels and returns flat 2D primitives (polygons, lines, discs, labels, beams)
 * in painter's order. Painting them is a few lines per platform: the Compose UI draws them on a Canvas.
 * Coordinates are metres: x from the nose door (0) towards the tail, y to the right (negative = left side),
 * z up, with the cabin floor at FLOOR.
 */

/** A colour: 0–255 channels and alpha 0–1. */
data class Rgba(val r: Int, val g: Int, val b: Int, val a: Float = 1f) {
    fun alpha(a: Float): Rgba = copy(a = a.coerceIn(0f, 1f))

    /** Multiplies the channels by [k], as a face turned away from the light. */
    fun shade(k: Double): Rgba = Rgba(ch(r * k), ch(g * k), ch(b * k), a)

    /** Moves the channels [k] of the way towards white. */
    fun lighten(k: Double): Rgba = Rgba(ch(r + (255 - r) * k), ch(g + (255 - g) * k), ch(b + (255 - b) * k), a)

    companion object {
        private fun ch(v: Double) = v.roundToInt().coerceIn(0, 255)

        fun hex(rgb: Int, a: Float = 1f) = Rgba((rgb shr 16) and 255, (rgb shr 8) and 255, rgb and 255, a)
    }
}

/** What the twin draws, already projected to screen pixels. Painted in list order. */
sealed interface Prim

/** A closed polygon; xy holds x0, y0, x1, y1, … */
class Polygon(val xy: FloatArray, val fill: Rgba?, val stroke: Rgba? = null, val width: Float = 1f) : Prim

/** An open polyline. */
class Polyline(val xy: FloatArray, val color: Rgba, val width: Float, val round: Boolean = false) : Prim

class Disc(val x: Float, val y: Float, val r: Float, val fill: Rgba) : Prim

/** Text centred on (x, y), drawn with a dark outline so it reads over anything. */
class Label(val x: Float, val y: Float, val text: String, val color: Rgba, val size: Float) : Prim

/** A line that fades from [color] at (x0, y0) to transparent at (x1, y1): the light beam over an alert. */
class Beam(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val color: Rgba, val width: Float) : Prim

/** A projected point: screen x, y in pixels and the distance along the view direction. */
class Pt(val x: Float, val y: Float, val depth: Double)

enum class TwinView(val th: Double, val ph: Double, val k: Double) {
    ORBIT(-2.15, 0.5, 1.0),
    TOP(-PI / 2, 1.5, 1.12),
    SIDE(-PI / 2, 0.1, 1.05),
}

/**
 * Orbit camera around a target point. Every change sets a goal; [step] eases towards it, so views, zoom and
 * "fly to this seat" all animate the same way.
 */
class TwinCamera {
    var th = TwinView.ORBIT.th; private set
    var ph = TwinView.ORBIT.ph; private set
    var dist = 62.0; private set
    var tx = HOME_X; private set
    var ty = 0.0; private set
    var tz = HOME_Z; private set

    private var gTh = th
    private var gPh = ph
    private var gTx = tx
    private var gTy = ty
    private var gTz = tz

    var view = TwinView.ORBIT; private set
    var zoom = 1.0; private set
    var spinning = true; private set
    var focused = false; private set

    /** Distance that fits the whole aircraft on screen, from the last [step]. */
    var fit = 62.0; private set

    /** True when the view is taller than wide; the orbit view then looks along the cabin. */
    var portrait = false; private set

    private var focusDist = 30.0

    fun setView(v: TwinView) {
        view = v
        zoom = 1.0
        focused = false
        spinning = v == TwinView.ORBIT
        gTh = orbitTh(v); gPh = orbitPh(v)
        gTx = HOME_X; gTy = 0.0; gTz = HOME_Z
    }

    /** Glides to a point in the cabin and stops spinning, keeping the current angle. */
    fun flyTo(x: Double, y: Double, z: Double = FLOOR + 0.6, distance: Double = 30.0) {
        focused = true
        spinning = false
        zoom = 1.0
        focusDist = distance
        if (view != TwinView.ORBIT) { view = TwinView.ORBIT; gTh = orbitTh(TwinView.ORBIT) }
        gTx = x; gTy = y * 0.5; gTz = z
        gPh = maxOf(gPh, 0.82)
    }

    /** Frames one cabin from above and behind. */
    fun flyToCabin(x0: Double, x1: Double) {
        focused = true
        spinning = false
        zoom = 1.0
        focusDist = maxOf(11.0, (x1 - x0) * 1.35)
        if (view != TwinView.ORBIT) view = TwinView.ORBIT
        gTx = (x0 + x1) / 2; gTy = 0.0; gTz = FLOOR + 0.2
        gPh = gPh.coerceIn(0.95, 1.15); gTh = -2.35
    }

    /** Back to the whole aircraft in the current view. */
    fun home() {
        focused = false
        zoom = 1.0
        gTx = HOME_X; gTy = 0.0; gTz = HOME_Z
        gPh = orbitPh(view)
    }

    fun toggleSpin() { spinning = !spinning }

    fun drag(dxPx: Float, dyPx: Float) {
        th -= dxPx * 0.006
        ph = (ph + dyPx * 0.005).coerceIn(0.04, 1.52)
        gTh = th; gPh = ph
    }

    fun zoomBy(f: Double) {
        zoom = (zoom * f).coerceIn(0.6, 8.0)
    }

    fun zoomTo(z: Double) {
        zoom = z.coerceIn(0.6, 8.0)
    }

    private fun orbitTh(v: TwinView) = if (v == TwinView.ORBIT && portrait) -2.72 else v.th
    private fun orbitPh(v: TwinView) = if (v == TwinView.ORBIT && portrait) 0.42 else v.ph

    fun step(dtS: Double, width: Float, height: Float) {
        val aspect = if (height > 0f) width / height else 1f
        val wasPortrait = portrait
        portrait = aspect < 1.1f
        fit = if (portrait) 66.0 else 62.0 * (2.2 / aspect).coerceIn(1.0, 1.4)
        if (wasPortrait != portrait && view == TwinView.ORBIT && !focused) { gTh = orbitTh(view); gPh = orbitPh(view) }
        if (spinning && view == TwinView.ORBIT) gTh += dtS * 0.09
        val k = 1 - exp(-dtS * 4.4)
        th += (gTh - th) * k; ph += (gPh - ph) * k
        tx += (gTx - tx) * k; ty += (gTy - ty) * k; tz += (gTz - tz) * k
        val gD = (if (focused) focusDist else fit * view.k) / zoom
        dist += (gD - dist) * k
    }

    /** Jumps to the goal at once: the first frame, and tests. */
    fun settle(width: Float, height: Float) {
        step(0.0, width, height)
        if (view == TwinView.ORBIT && !focused) { gTh = orbitTh(view); gPh = orbitPh(view) }
        th = gTh; ph = gPh; tx = gTx; ty = gTy; tz = gTz
        dist = (if (focused) focusDist else fit * view.k) / zoom
    }

    companion object {
        const val HOME_X = 24.0
        const val HOME_Z = -0.6
        val FOV_HALF = 15 * PI / 180
    }
}

/** Projects world points for one frame. */
class Projector(cam: TwinCamera, val width: Float, val height: Float) {
    val cx: Double
    val cy: Double
    val cz: Double
    private val fx: Double
    private val fy: Double
    private val fz: Double
    private val rx: Double
    private val ry: Double
    private val ux: Double
    private val uy: Double
    private val uz: Double

    /** Focal length in pixels. */
    val fp: Double

    init {
        val cp = cos(cam.ph)
        cx = cam.tx + cam.dist * cp * cos(cam.th)
        cy = cam.ty + cam.dist * cp * sin(cam.th)
        cz = cam.tz + cam.dist * sin(cam.ph)
        var ax = cam.tx - cx; var ay = cam.ty - cy; var az = cam.tz - cz
        var l = sqrt(ax * ax + ay * ay + az * az).takeIf { it > 0 } ?: 1.0
        fx = ax / l; fy = ay / l; fz = az / l
        // right = forward × up(0, 0, 1)
        ax = fy; ay = -fx; az = 0.0
        l = sqrt(ax * ax + ay * ay).takeIf { it > 1e-9 } ?: 1.0
        rx = ax / l; ry = ay / l
        // up = right × forward
        ux = ry * fz
        uy = -rx * fz
        uz = rx * fy - ry * fx
        fp = (height / 2) / tan(TwinCamera.FOV_HALF)
    }

    /** Screen position of a world point, or null when it is behind the camera. */
    fun p(x: Double, y: Double, z: Double): Pt? {
        val vx = x - cx; val vy = y - cy; val vz = z - cz
        val zc = vx * fx + vy * fy + vz * fz
        if (zc < 0.3) return null
        val sx = width / 2 + (vx * rx + vy * ry) * fp / zc
        val sy = height / 2 - (vx * ux + vy * uy + vz * uz) * fp / zc
        return Pt(sx.toFloat(), sy.toFloat(), zc)
    }

    /** Pixels per metre at a distance. */
    fun scale(depth: Double): Double = fp / depth
}

const val FLOOR = -1.05
const val FUSELAGE_R = 2.98

/** Collects primitives; helpers take world coordinates. */
class Painter(val pr: Projector) {
    val prims = ArrayList<Prim>(4096)

    fun line(pts: List<Pt?>, color: Rgba, width: Float, round: Boolean = false) {
        var run = ArrayList<Pt>()
        fun flush() {
            if (run.size >= 2) prims += Polyline(run.flat(), color, width, round)
            run = ArrayList()
        }
        for (p in pts) if (p == null) flush() else run += p
        flush()
    }

    fun poly(pts: List<Pt?>, fill: Rgba?, stroke: Rgba? = null, width: Float = 1f) {
        if (pts.any { it == null }) return
        @Suppress("UNCHECKED_CAST")
        prims += Polygon((pts as List<Pt>).flat(), fill, stroke, width)
    }

    fun disc(p: Pt?, r: Double, fill: Rgba) {
        if (p != null) prims += Disc(p.x, p.y, r.toFloat(), fill)
    }

    fun label(p: Pt?, text: String, color: Rgba, size: Float = 11f) {
        if (p != null) prims += Label(p.x, p.y, text, color, size)
    }

    /** Any six-faced solid given as 8 corners (bottom 0–3, top 4–7); faces turned away from the camera are skipped. */
    fun hexa(v: Array<DoubleArray>, c: Rgba, stroke: Rgba? = null) {
        val pv = arrayOfNulls<Pt>(8)
        for (i in 0 until 8) pv[i] = pr.p(v[i][0], v[i][1], v[i][2]) ?: return
        var mx = 0.0; var my = 0.0; var mz = 0.0
        for (q in v) { mx += q[0]; my += q[1]; mz += q[2] }
        mx /= 8; my /= 8; mz /= 8
        for (f in HEX_FACES) {
            val a = v[f[0]]; val b = v[f[1]]; val e = v[f[2]]; val d = v[f[3]]
            val u1x = b[0] - a[0]; val u1y = b[1] - a[1]; val u1z = b[2] - a[2]
            val u2x = d[0] - a[0]; val u2y = d[1] - a[1]; val u2z = d[2] - a[2]
            var nx = u1y * u2z - u1z * u2y; var ny = u1z * u2x - u1x * u2z; var nz = u1x * u2y - u1y * u2x
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len < 1e-9) continue
            val cx = (a[0] + b[0] + e[0] + d[0]) / 4; val cy = (a[1] + b[1] + e[1] + d[1]) / 4; val cz = (a[2] + b[2] + e[2] + d[2]) / 4
            if (nx * (cx - mx) + ny * (cy - my) + nz * (cz - mz) < 0) { nx = -nx; ny = -ny; nz = -nz }
            if (nx * (pr.cx - cx) + ny * (pr.cy - cy) + nz * (pr.cz - cz) <= 0) continue
            val k = when {
                nz / len > 0.55 -> SHADE_TOP
                kotlin.math.abs(nx) >= kotlin.math.abs(ny) -> if (nx < 0) SHADE_FRONT else SHADE_BACK
                else -> if (ny < 0) SHADE_LEFT else SHADE_RIGHT
            }
            val p0 = pv[f[0]]!!; val p1 = pv[f[1]]!!; val p2 = pv[f[2]]!!; val p3 = pv[f[3]]!!
            prims += Polygon(floatArrayOf(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, p3.x, p3.y), c.shade(k), stroke, 0.8f)
        }
    }

    fun box(x0: Double, x1: Double, y0: Double, y1: Double, z0: Double, z1: Double, c: Rgba, stroke: Rgba? = null) =
        hexa(boxV(x0, x1, y0, y1, z0, z1), c, stroke)

    companion object {
        private val HEX_FACES = arrayOf(intArrayOf(0, 1, 2, 3), intArrayOf(4, 5, 6, 7), intArrayOf(0, 1, 5, 4), intArrayOf(3, 2, 6, 7), intArrayOf(0, 3, 7, 4), intArrayOf(1, 2, 6, 5))
        const val SHADE_TOP = 1.0
        const val SHADE_LEFT = 0.8
        const val SHADE_RIGHT = 0.62
        const val SHADE_FRONT = 0.72
        const val SHADE_BACK = 0.52

        fun boxV(x0: Double, x1: Double, y0: Double, y1: Double, z0: Double, z1: Double): Array<DoubleArray> = arrayOf(
            doubleArrayOf(x0, y0, z0), doubleArrayOf(x1, y0, z0), doubleArrayOf(x1, y1, z0), doubleArrayOf(x0, y1, z0),
            doubleArrayOf(x0, y0, z1), doubleArrayOf(x1, y0, z1), doubleArrayOf(x1, y1, z1), doubleArrayOf(x0, y1, z1),
        )

        /** A board from A to B in the x–z plane, [t] thick towards the tail. */
        fun slabV(ax: Double, az: Double, bx: Double, bz: Double, y0: Double, y1: Double, t: Double): Array<DoubleArray> {
            val l = sqrt((bx - ax) * (bx - ax) + (bz - az) * (bz - az)).takeIf { it > 0 } ?: 1.0
            val nx = (bz - az) / l * t; val nz = -(bx - ax) / l * t
            return arrayOf(
                doubleArrayOf(ax, y0, az), doubleArrayOf(bx, y0, bz), doubleArrayOf(bx, y1, bz), doubleArrayOf(ax, y1, az),
                doubleArrayOf(ax + nx, y0, az + nz), doubleArrayOf(bx + nx, y0, bz + nz), doubleArrayOf(bx + nx, y1, bz + nz), doubleArrayOf(ax + nx, y1, az + nz),
            )
        }
    }
}

private fun List<Pt>.flat(): FloatArray {
    val a = FloatArray(size * 2)
    for (i in indices) { a[2 * i] = this[i].x; a[2 * i + 1] = this[i].y }
    return a
}
