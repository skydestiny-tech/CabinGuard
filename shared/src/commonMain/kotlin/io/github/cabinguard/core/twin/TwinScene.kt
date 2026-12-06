package io.github.cabinguard.core.twin

import io.github.cabinguard.core.alerts.AlertStatus
import io.github.cabinguard.core.alerts.AlertType
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.CabinClass
import io.github.cabinguard.core.cabin.Seat
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.demo.DemoSnapshot
import io.github.cabinguard.core.demo.FlightPhase
import io.github.cabinguard.core.demo.PassengerView
import io.github.cabinguard.core.evacuation.Assist
import io.github.cabinguard.core.sensing.Activity
import io.github.cabinguard.core.sensing.TurbulenceLevel
import io.github.cabinguard.core.util.stableHash
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Which property colours the seats, as on the 2D map. */
/** What the seat colours show. CLIMATE: the zone's air temperature; HYGIENE: unwell passengers and their contact seats;
 * ITEMS: seats whose pocket or bag was left behind. */
enum class TwinLayer { PHONES, BELTS, ACTIVITY, HEAT, CLIMATE, HYGIENE, ITEMS, EXITS }

/** Words the twin writes into the scene, supplied in the UI language. */
class TwinLabels(val cabinClass: (CabinClass) -> String, val lavatory: (Char) -> String)

class SeatHit(val seat: SeatId, val x: Float, val y: Float, val depth: Double)

class TwinFrame(val prims: List<Prim>, val hits: List<SeatHit>) {
    /** The seat drawn nearest the camera within [radius] pixels of a tap. */
    fun seatAt(x: Float, y: Float, radius: Float = 24f): SeatId? = hits
        .filter { (it.x - x) * (it.x - x) + (it.y - y) * (it.y - y) <= radius * radius }
        .minByOrNull { it.depth + sqrt(((it.x - x) * (it.x - x) + (it.y - y) * (it.y - y)).toDouble()) * 0.02 }
        ?.seat
}

/**
 * Turns a [DemoSnapshot] into a frame of the 3D twin. Keeps the camera and a little motion state
 * (walking crew, the runway moving under the aircraft) between frames.
 */
class TwinRenderer {
    val camera = TwinCamera()
    private var started = false
    private var groundOffset = 0.0
    private val crewLast = HashMap<String, DoubleArray>()

    fun frame(
        s: DemoSnapshot,
        width: Float,
        height: Float,
        timeS: Double,
        dtS: Double,
        layer: TwinLayer,
        selected: SeatId?,
        labels: TwinLabels,
        lowDetail: Boolean = false,
        showPeople: Boolean = true,
    ): TwinFrame {
        if (!started || dtS > 1.0) { camera.settle(width, height); started = true } else camera.step(dtS, width, height)
        groundOffset += groundSpeed(s.phase) * dtS
        val pr = Projector(camera, width, height)
        val pt = Painter(pr)
        val scene = Scene(s, pr, pt, timeS, dtS, layer, selected, labels, lowDetail, showPeople)
        scene.draw()
        return TwinFrame(pt.prims, scene.hits)
    }

    private fun groundSpeed(phase: FlightPhase): Double = when (phase) {
        FlightPhase.TAKEOFF_ROLL -> 58.0
        FlightPhase.LANDING -> 42.0
        FlightPhase.REJECTED_TAKEOFF -> 24.0
        FlightPhase.TAXI_IN -> 7.0
        else -> 0.0
    }

    private inner class Scene(
        val s: DemoSnapshot,
        val pr: Projector,
        val pt: Painter,
        val t: Double,
        val dt: Double,
        val layer: TwinLayer,
        val selected: SeatId?,
        val labels: TwinLabels,
        val lowDetail: Boolean,
        val showPeople: Boolean,
    ) {
        val hits = ArrayList<SeatHit>(A350.seats.size)
        private val items = ArrayList<Item>(1200)
        private val pax = s.passengers.associateBy { it.seat }
        private val evac = s.evacuation
        private val onGround = !s.phase.airborne
        private val groundZ = -5.7 - s.altitudeFt * 0.004
        private val zoneLevel = s.turbulence.zones
        private val zoneTemp: Map<io.github.cabinguard.core.cabin.CabinZone, Double> =
            if (layer == TwinLayer.CLIMATE) io.github.cabinguard.core.climate.CabinClimate.of(s).zones.associate { it.zone to it.temperatureC } else emptyMap()
        private val unwellSeats: Set<SeatId> = if (layer == TwinLayer.HYGIENE) s.passengers.filter { it.unwell }.map { it.seat }.toSet() else emptySet()
        private val contactSeats: Set<SeatId> =
            if (unwellSeats.isEmpty()) emptySet() else io.github.cabinguard.core.hygiene.CleaningPlanner.contactSeats(unwellSeats) - unwellSeats
        private val itemSeats: Set<SeatId> =
            if (layer == TwinLayer.ITEMS) s.left.flatMap { listOfNotNull(it.owner, SeatId.parse(it.location)) }.toSet() else emptySet()
        private val maxTurb = zoneLevel.values.maxOfOrNull { it.ordinal } ?: 0

        private fun p(x: Double, y: Double, z: Double) = pr.p(x, y, z)

        fun draw() {
            if (s.altitudeFt < 2500) ground()
            airframe()
            cabin()
            if (s.flight.gear != io.github.cabinguard.core.flight.GearState.UP) gear()
            seats()
            lavatories()
            carts()
            people()
            items.sortByDescending { it.depth }
            for (it in items) it.draw()
            beams()
            classLabels()
        }

        // ---------------------------------------------------------------- outside
        private fun ground() {
            val a = (1 - s.altitudeFt / 2500.0).toFloat()
            val x0 = -90.0; val x1 = 150.0; val zg = groundZ
            pt.poly(listOf(p(x0, -24.0, zg), p(x1, -24.0, zg), p(x1, 24.0, zg), p(x0, 24.0, zg)), Rgba(34, 42, 54, 0.75f * a), Rgba(140, 160, 185, 0.45f * a), 1.2f)
            val off = ((groundOffset % 50) + 50) % 50
            var x = x0 + off
            while (x < x1) { pt.line(listOf(p(x, 0.0, zg), p(min(x + 28, x1), 0.0, zg)), Rgba(233, 238, 244, 0.75f * a), 2f); x += 50 }
            for (y in listOf(-21.0, 21.0)) pt.line(listOf(p(x0, y, zg), p(x1, y, zg)), Rgba(233, 238, 244, 0.4f * a), 1f)
            x = x0 + ((groundOffset % 25) + 25) % 25
            while (x < x1) {
                for (sg in listOf(-1, 1)) pt.line(listOf(p(x, sg * 25.0, zg), p(x, sg * 70.0, zg)), Rgba(110, 150, 190, 0.12f * a), 1f)
                x += 25
            }
        }

        private fun radiusAt(x: Double) = when {
            x < -1 -> FUSELAGE_R * sqrt(max(0.0, 1 - sq((-1 - x) / 8.2)))
            x > 50.8 -> FUSELAGE_R * (1 - 0.8 * pow(min(1.0, (x - 50.8) / 11.2), 1.25))
            else -> FUSELAGE_R
        }

        private fun centerZ(x: Double) = when {
            x < -1 -> -0.45 * sq((-1 - x) / 8.2)
            x > 50.8 -> 1.35 * pow(min(1.0, (x - 50.8) / 11.2), 1.6)
            else -> 0.0
        }

        private fun airframe() {
            val wire = Rgba(110, 150, 190, 0.35f)
            val skin = Rgba(80, 120, 160, 0.07f)
            for (side in listOf(-1.0, 1.0)) {
                pt.poly(listOf(p(18.6, side * 2.6, -2.05), p(36.4, side * 31.2, -0.55), p(39.6, side * 32.3, -0.45), p(31.6, side * 2.6, -2.05)), skin, wire, 1.2f)
                pt.line(listOf(p(38.5, side * 32, -0.5), p(40.2, side * 32.4, 2.6)), wire, 1.2f)
                pt.poly(listOf(p(54.5, side * 1.2, 1.3), p(60.5, side * 9.3, 1.7), p(62.3, side * 9.3, 1.7), p(61.2, side * 1.2, 1.3)), skin, wire.alpha(0.32f), 1f)
                val ey = side * 9.6; val ez = -3.25
                for (ex in listOf(18.2, 23.6)) pt.line((0..20).map { k -> val a = k / 20.0 * 2 * PI; p(ex, ey + cos(a) * 1.5, ez + sin(a) * 1.5) }, wire, 1f)
                for (a in listOf(0.0, PI / 2, PI, PI * 1.5)) pt.line(listOf(p(18.2, ey + cos(a) * 1.5, ez + sin(a) * 1.5), p(23.6, ey + cos(a) * 1.3, ez + sin(a) * 1.3)), wire.alpha(0.25f), 1f)
                // the fan, turning
                // speed from that engine's N1 (engine 1 is the left one); stopped at the gate with the engines off
                val fan = t * 9.0 * (s.flight.n1.getOrElse(if (side < 0) 0 else 1) { 84.0 } / 84.0)
                for (b in 0 until 6) { val a = fan + b * PI / 3; pt.line(listOf(p(18.25, ey, ez), p(18.25, ey + cos(a) * 1.35, ez + sin(a) * 1.35)), wire.alpha(0.3f), 1f) }
                pt.line(listOf(p(21.0, ey, ez + 1.4), p(23.5, side * 7.5, -1.6)), wire.alpha(0.3f), 1f)
            }
            pt.poly(listOf(p(52.5, 0.0, 2.6), p(59.2, 0.0, 11.6), p(62.6, 0.0, 11.6), p(62.4, 0.0, 2.2)), skin, wire, 1.2f)
            val xs = ArrayList<Double>()
            var x = -9.2
            while (x <= 63) { xs += x; x += if (x < -1 || x > 50) 1.1 else 2.6 }
            for (xx in xs) {
                val r = radiusAt(xx); val zc = centerZ(xx)
                pt.line((0..32).map { k -> val a = k / 32.0 * 2 * PI; p(xx, cos(a) * r, zc + sin(a) * r) }, Rgba(110, 150, 190, 0.13f), 1f)
            }
            for (k in 0 until 16) {
                val a = k / 16.0 * 2 * PI
                pt.line(xs.map { xx -> p(xx, cos(a) * radiusAt(xx), centerZ(xx) + sin(a) * radiusAt(xx)) }, Rgba(110, 150, 190, 0.16f), 1f)
            }
            val wy = sqrt(FUSELAGE_R * FUSELAGE_R - 0.09)
            for (side in listOf(-1.0, 1.0)) pt.line(xs.filter { it > -3 && it < 52 }.map { xx -> p(xx, side * wy, 0.3) }, Rgba(56, 198, 224, 0.35f), 1.3f)
            pt.line(listOf(p(-7.6, -1.1, 0.55), p(-6.6, 0.0, 0.9), p(-7.6, 1.1, 0.55)), Rgba(56, 198, 224, 0.6f), 2f)
        }

        private fun gear() {
            val strut = Rgba(150, 165, 185, 0.8f)
            val wheelZ = groundZ + 0.6
            for ((gx, gy) in listOf(3.6 to 0.0, 26.8 to -4.6, 26.8 to 4.6)) {
                pt.line(listOf(p(gx, gy, -2.5), p(gx, gy, wheelZ)), strut, 2.2f, round = true)
                for (dx in listOf(-0.7, 0.7)) {
                    if (gy == 0.0 && dx > 0) continue
                    val c = p(gx + if (gy == 0.0) 0.0 else dx, gy, wheelZ) ?: continue
                    val r = pr.scale(c.depth) * 0.6
                    pt.disc(c, r, Rgba(32, 36, 44))
                    pt.disc(c, r * 0.45, Rgba(120, 132, 150))
                }
            }
        }

        // ---------------------------------------------------------------- cabin shell
        private fun cabin() {
            val hw = 2.62
            pt.poly(listOf(p(-0.9, -hw, FLOOR), p(50.8, -hw, FLOOR), p(50.8, hw, FLOOR), p(-0.9, hw, FLOOR)), Rgba(13, 19, 27, 0.94f), Rgba(110, 150, 190, 0.35f), 1f)
            for ((zone, level) in zoneLevel) {
                if (level == TurbulenceLevel.NONE) continue
                val c = TURB[level.ordinal] ?: continue
                val a0 = max(zone.x0, -0.9); val a1 = min(zone.x1, 50.8)
                pt.poly(listOf(p(a0, -hw, FLOOR), p(a1, -hw, FLOOR), p(a1, hw, FLOOR), p(a0, hw, FLOOR)), c.alpha((0.16 + 0.05 * level.ordinal + 0.04 * sin(t * 4)).toFloat()))
            }
            for (xx in listOf(17.6, 33.5)) pt.line(listOf(p(xx, -hw, FLOOR), p(xx, hw, FLOOR)), Rgba(110, 150, 190, 0.25f), 1f)
            for (g in GALLEYS) items += Item(depthOf((g[0] + g[1]) / 2, (g[2] + g[3]) / 2, FLOOR + 1)) {
                pt.box(g[0], g[1], g[2], g[3], FLOOR, FLOOR + 1.9, Rgba(120, 140, 165, 0.14f), Rgba(160, 185, 210, 0.3f))
            }
            for (d in A350.doors) {
                val side = d.side.sign.toDouble()
                val y = side * 2.9
                val c = doorColor(d.id)
                pt.poly(listOf(p(d.x - 0.55, y, FLOOR + 0.05), p(d.x + 0.55, y, FLOOR + 0.05), p(d.x + 0.55, y, FLOOR + 1.95), p(d.x - 0.55, y, FLOOR + 1.95)), c.alpha(0.22f), c.alpha(0.95f), 1.4f)
                pt.label(p(d.x, side * 3.75, FLOOR + 1.1), d.id, c, 11f)
                if (evac != null && d.id !in evac.blocked) {
                    // the slide, down to the ground
                    pt.poly(
                        listOf(p(d.x - 0.55, side * 3.0, FLOOR), p(d.x + 0.55, side * 3.0, FLOOR), p(d.x + 0.95, side * 10.5, groundZ + 0.15), p(d.x - 0.95, side * 10.5, groundZ + 0.15)),
                        Rgba(240, 200, 74, 0.5f), Rgba(240, 200, 74, 0.9f), 1.2f,
                    )
                }
            }
        }

        private fun doorColor(id: String): Rgba {
            if (evac != null) return if (id in evac.blocked) WARN else OK
            val armed = s.doorsArmed[id] ?: false
            return if (onGround) (if (armed) CYAN else Rgba(170, 180, 195)) else (if (armed) OK else WARN)
        }

        // ---------------------------------------------------------------- seats and passengers
        private fun seats() {
            for (seat in A350.seats) {
                val pv = pax[seat.id]
                val level = zoneLevel[A350.zoneOf(seat.x)]?.ordinal ?: 0
                val bounce = if (level == 0) 0.0 else BOUNCE[level] * sin(t * (7 + level * 3) + seat.x * 1.7 + seat.y * 2.3)
                val z0 = FLOOR + bounce
                val pc = p(seat.x, seat.y, z0 + 0.5) ?: continue
                hits += SeatHit(seat.id, pc.x, pc.y, pc.depth)
                var c = seatColor(pv)
                if (pv != null && (pv.thermal == Severity.WARNING || pv.help == io.github.cabinguard.core.demo.HelpKind.SMOKE)) c = c.shade(0.7 + 0.3 * sin(t * 9))
                val seated = showPeople && pv != null && pv.occupied && !pv.gone && evac == null
                items += Item(pc.depth + 0.005) { seat(seat, z0, c, if (seated) pv else null, pc) }
                if (seat.id == selected) items += Item(pc.depth - 0.5) {
                    val hx = seat.cabinClass.depth / 2; val hy = WIDTH.getValue(seat.cabinClass) / 2 - 0.03
                    pt.poly(listOf(p(seat.x - hx, seat.y - hy, z0 + 0.47), p(seat.x + hx, seat.y - hy, z0 + 0.47), p(seat.x + hx, seat.y + hy, z0 + 0.47), p(seat.x - hx, seat.y + hy, z0 + 0.47)), null, Rgba(255, 255, 255), 2f)
                }
            }
        }

        private fun seatColor(pv: PassengerView?): Rgba {
            if (pv == null || pv.gone || evac != null) return EMPTY
            val base = when (layer) {
                TwinLayer.PHONES -> when {
                    pv.thermal == Severity.CAUTION -> CAUT
                    !pv.sharing -> EMPTY
                    (zoneLevel[A350.zoneOf(A350.seat(pv.seat).x)]?.ordinal ?: 0) > 0 -> TURB[zoneLevel[A350.zoneOf(A350.seat(pv.seat).x)]!!.ordinal]!!
                    else -> Rgba(46, 94, 72)
                }
                TwinLayer.BELTS -> when {
                    !pv.occupied -> AWAY
                    !pv.buckled && s.beltSign -> CAUT_SEAT
                    !pv.buckled -> Rgba(46, 94, 72)
                    else -> FASTENED
                }
                TwinLayer.ACTIVITY -> ACTIVITY.getValue(pv.activity)
                TwinLayer.HEAT -> {
                    val temp = pv.temperatureC
                    when {
                        pv.thermal == Severity.WARNING -> WARN
                        pv.thermal == Severity.CAUTION -> CAUT
                        !pv.sharing || temp == null -> Rgba(42, 50, 62)
                        temp >= 40 -> WARN
                        temp >= 37 -> CAUT
                        else -> Rgba(46, 94, 122)
                    }
                }
                TwinLayer.CLIMATE -> climateColor(zoneTemp[A350.zoneOf(A350.seat(pv.seat).x)])
                TwinLayer.HYGIENE -> when (pv.seat) {
                    in unwellSeats -> WARN
                    in contactSeats -> CAUT
                    else -> if (pv.occupied) Rgba(46, 94, 72) else AWAY
                }
                TwinLayer.ITEMS -> if (pv.seat in itemSeats) CAUT else if (pv.occupied) Rgba(46, 94, 72) else AWAY
                TwinLayer.EXITS -> DOORS[A350.nearestDoor(pv.seat).id] ?: EMPTY
            }
            return when {
                pv.help != null -> if (pv.help == io.github.cabinguard.core.demo.HelpKind.SMOKE) WARN else CALL
                pv.thermal == Severity.WARNING -> WARN
                else -> base
            }
        }

        /** Blue below the comfort band, teal inside it, amber then red above it. */
        private fun climateColor(t: Double?): Rgba = when {
            t == null -> EMPTY
            t < io.github.cabinguard.core.climate.ZoneClimate.COMFORT_MIN -> Rgba(64, 120, 220)
            t <= io.github.cabinguard.core.climate.ZoneClimate.COMFORT_MAX -> Rgba(38, 140, 128)
            t <= 27.0 -> CAUT
            else -> WARN
        }

        private fun seat(st: Seat, z0: Double, c: Rgba, person: PassengerView?, pc: Pt) {
            val cls = st.cabinClass
            val g = SG.getValue(cls)
            val hx = cls.depth / 2; val hy = WIDTH.getValue(cls) / 2 - 0.03
            val x = st.x; val y = st.y
            val det = !lowDetail && pr.scale(pc.depth) > 22
            val rec = when {
                person == null || !person.reclined -> 0.0
                cls == CabinClass.BUSINESS && person.activity == Activity.SLEEPING -> 1.0
                else -> 0.75
            }
            val th = g.th0 + rec * g.thR
            val bed = cls == CabinClass.BUSINESS && rec > 0.9
            val sn = sin(th); val cs = cos(th)
            val ax = x + hx - 0.1 - g.t; val az = z0 + g.pan
            val lean = max(0.0, (sn - sin(g.th0)) * 0.62)
            val camFront = pr.cx < ax
            val parts = ArrayList<Part>(10)
            fun add(order: Int, px: Double, py: Double, pz: Double, f: () -> Unit) {
                parts += Part(order, sq(px - pr.cx) + sq(py - pr.cy) + sq(pz - pr.cz), f)
            }
            val backOrder = if (camFront) 0 else 4
            val head = c.lighten(0.45)
            if (bed) {
                add(1, x - 0.15, y, z0 + 0.4) { pt.box(x - hx - 0.36, x + hx - 0.08, y - hy, y + hy, z0 + if (det) 0.32 else 0.1, z0 + 0.46, c) }
                add(backOrder, x + hx - 0.05, y, z0 + 0.52) { pt.hexa(Painter.slabV(ax, az, ax + 0.22, az + 0.06, y - hy, y + hy, g.t), c) }
            } else {
                add(1, x - 0.02, y, z0 + 0.38) { pt.box(x - hx, x + hx - 0.1, y - hy, y + hy, z0 + if (det) 0.3 else 0.08, z0 + 0.46, c) }
                val l1 = g.l * (1 - g.hr)
                add(backOrder, ax + sn * l1 / 2 + g.t / 2, y, az + cs * l1 / 2) { pt.hexa(Painter.slabV(ax, az, ax + sn * l1, az + cs * l1, y - hy, y + hy, g.t), c) }
                if (g.hr > 0) add(backOrder, ax + sn * (l1 + g.l) / 2 + g.t / 2, y, az + cs * (l1 + g.l) / 2) {
                    pt.hexa(Painter.slabV(ax + sn * l1, az + cs * l1, ax + sn * g.l, az + cs * g.l, y - hy + 0.02, y + hy - 0.02, g.t * 1.1), head)
                }
            }
            val side = if (y < 0) -1.0 else 1.0
            if (cls == CabinClass.BUSINESS) {
                add(backOrder, x + hx, y, z0 + 0.6) { pt.box(x + hx - 0.06, x + hx + 0.04, y - hy - 0.1, y + hy + 0.1, z0, z0 + 1.08, Rgba(62, 72, 88, 0.78f)) }
                add(1, x - 0.05, y + side * (hy + 0.12), z0 + 0.32) {
                    val a = y + side * (hy + 0.02); val b = y + side * (hy + 0.2)
                    pt.box(x - hx - 0.05, x + hx - 0.1, min(a, b), max(a, b), z0, z0 + 0.64, Rgba(128, 116, 98))
                }
                if (det) add(1, x - hx - 0.2, y, z0 + 0.2) { pt.box(x - hx - 0.36, x - hx - 0.05, y - 0.22, y + 0.22, z0, z0 + if (bed) 0.32 else 0.4, Rgba(46, 54, 66)) }
            }
            if (det) {
                if (!bed) add(1, x - 0.05, y, z0 + 0.15) { pt.box(x - hx + 0.06, x + hx - 0.2, y - hy + 0.05, y + hy - 0.05, z0, z0 + 0.3, Rgba(34, 40, 50)) }
                if (g.arm > 0) for (sg in listOf(-1.0, 1.0)) add(1, x - 0.02, y + sg * hy, z0 + 0.6) {
                    pt.box(x - hx + 0.05, x + hx - 0.1, y + sg * hy - g.arm, y + sg * hy + g.arm, z0 + 0.56, z0 + 0.63, Rgba(58, 66, 80))
                }
                screen(st, z0, person)?.let { (pts, fill) -> add(2, pts[0][0], y, pts[0][2]) { screenQuad(pts, fill) } }
                if (person != null && person.trayDown) {
                    val tx0 = x - hx - if (cls == CabinClass.BUSINESS) 0.22 else 0.27
                    val tx1 = x - hx + if (cls == CabinClass.BUSINESS) 0.1 else 0.03
                    val tw = when (cls) { CabinClass.BUSINESS -> 0.24; CabinClass.PREMIUM -> 0.21; else -> 0.19 }
                    val tz = z0 + 0.7
                    add(2, (tx0 + tx1) / 2, y, tz) {
                        pt.box(tx0, tx1, y - tw, y + tw, tz - 0.02, tz, Rgba(188, 194, 204))
                        if (person.activity == Activity.LAPTOP) {
                            flat(tx0 + 0.06, tx1 - 0.03, y - 0.14, y + 0.14, tz + 0.002, Rgba(58, 64, 74))
                            pt.poly(listOf(p(tx0 + 0.06, y - 0.14, tz), p(tx0 + 0.06, y + 0.14, tz), p(tx0 + 0.04, y + 0.14, tz + 0.2), p(tx0 + 0.04, y - 0.14, tz + 0.2)), Rgba(207, 224, 255))
                        } else {
                            flat(tx0 + 0.04, tx1 - 0.04, y - 0.15, y + 0.15, tz + 0.003, Rgba(233, 230, 220))
                            flat(tx0 + 0.07, tx0 + 0.15, y - 0.1, y, tz + 0.006, Rgba(201, 120, 62))
                            flat(tx0 + 0.07, tx0 + 0.13, y + 0.03, y + 0.11, tz + 0.006, Rgba(106, 168, 79))
                        }
                    }
                }
            }
            if (person != null) {
                val lk = lookOf(st.id.toString())
                if (bed) add(3, x - 0.1, y, z0 + 0.6) { lying(x + hx - 0.3, x - hx - 0.3, y, z0 + 0.46, lk) }
                else add(3, x + 0.03 + lean * 0.5, y, z0 + 0.8) { seated(x, y, z0, lk, lean, person) }
            }
            parts.sortWith(compareBy<Part> { it.order }.thenByDescending { it.dist })
            for (q in parts) q.f()
        }

        private fun flat(x0: Double, x1: Double, y0: Double, y1: Double, z: Double, c: Rgba) {
            if (pr.cz < z) return
            pt.poly(listOf(p(x0, y0, z), p(x1, y0, z), p(x1, y1, z), p(x0, y1, z)), c)
        }

        /** The screen the passenger looks at: on the back of the seat ahead, or on the bulkhead. */
        private fun screen(st: Seat, z0: Double, person: PassengerView?): Pair<List<DoubleArray>, Rgba>? {
            val cls = st.cabinClass; val g = SG.getValue(cls)
            val (sw, sh) = g.screen
            val y = st.y
            val fill = when {
                person == null || person.activity != Activity.WATCHING -> Rgba(11, 15, 21)
                else -> FILM[(stableHash(st.id.toString() + (s.nowMs / 60_000)) % FILM.size).toInt()]
            }
            val ahead = if (cls == CabinClass.BUSINESS) null else seatAhead(st)
            return if (ahead != null) {
                val pa = pax[ahead.id]
                val tha = g.th0 + (if (pa != null && pa.reclined && pa.occupied) 0.75 else 0.0) * g.thR
                val s2 = sin(tha); val c2 = cos(tha)
                val bx = ahead.x + cls.depth / 2 - 0.1 - g.t; val bz = z0 + g.pan; val d = g.l * 0.5
                val cx = bx + s2 * d + c2 * (g.t + 0.008); val cz = bz + c2 * d - s2 * (g.t + 0.008)
                if (pr.cx < cx) return null
                listOf(
                    doubleArrayOf(cx - s2 * sh, y - sw, cz - c2 * sh), doubleArrayOf(cx - s2 * sh, y + sw, cz - c2 * sh),
                    doubleArrayOf(cx + s2 * sh, y + sw, cz + c2 * sh), doubleArrayOf(cx + s2 * sh, y - sw, cz + c2 * sh),
                ) to fill
            } else {
                val sx = st.x - cls.depth / 2 - if (cls == CabinClass.BUSINESS) 0.38 else 0.42
                val zc = z0 + if (cls == CabinClass.BUSINESS) 0.95 else 0.9
                if (pr.cx < sx) return null
                listOf(doubleArrayOf(sx, y - sw, zc - sh), doubleArrayOf(sx, y + sw, zc - sh), doubleArrayOf(sx, y + sw, zc + sh), doubleArrayOf(sx, y - sw, zc + sh)) to fill
            }
        }

        private fun screenQuad(pts: List<DoubleArray>, fill: Rgba) {
            pt.poly(pts.map { p(it[0], it[1], it[2]) }, fill, Rgba(120, 140, 165, 0.6f), 0.8f)
        }

        private fun seatAhead(st: Seat): Seat? {
            val rows = A350.rows
            val i = rows.indexOf(st.id.row)
            for (k in i - 1 downTo max(0, i - 2)) {
                val a = A350.seatOrNull(SeatId(rows[k], st.id.letter)) ?: continue
                if (a.cabinClass == st.cabinClass && st.x - a.x < st.cabinClass.pitch * 1.6) return a
                break
            }
            return null
        }

        // ---------------------------------------------------------------- figures
        private fun frontFacing(x: Double) = pr.cx < x && camera.ph < 1.15

        private fun head(h: Pt, r: Double, lk: Look, front: Boolean, closed: Boolean = false, bun: Boolean = false) {
            pt.disc(h, r, if (front) lk.skin else lk.hair)
            if (front) {
                val cap = FloatArray(2 * 13)
                for (k in 0..12) {
                    val a = PI * (1.08 + 0.84 * k / 12)
                    cap[2 * k] = (h.x + cos(a) * r * 1.04).toFloat(); cap[2 * k + 1] = (h.y - r * 0.12 + sin(a) * r * 1.04).toFloat()
                }
                pt.prims += Polygon(cap, lk.hair)
                if (lk.long) for (sg in listOf(-1, 1)) {
                    val x0 = (h.x + sg * r * 0.85 - r * 0.17).toFloat(); val x1 = (x0 + r * 0.34).toFloat()
                    val y0 = (h.y - r * 0.2).toFloat(); val y1 = (h.y + r * 1.05).toFloat()
                    pt.prims += Polygon(floatArrayOf(x0, y0, x1, y0, x1, y1, x0, y1), lk.hair)
                }
                if (r > 5) {
                    val eh = if (closed) r * 0.05 else r * 0.16; val ey = h.y + r * if (closed) 0.1 else 0.02
                    for (ex in listOf(-0.42, 0.22)) {
                        val x0 = (h.x + r * ex).toFloat(); val x1 = (x0 + r * 0.2).toFloat()
                        pt.prims += Polygon(floatArrayOf(x0, ey.toFloat(), x1, ey.toFloat(), x1, (ey + eh).toFloat(), x0, (ey + eh).toFloat()), Rgba(20, 20, 24, 0.75f))
                    }
                }
            }
            if (bun) pt.disc(Pt(h.x, (h.y - r * 0.95).toFloat(), h.depth), r * 0.42, lk.hair)
        }

        private fun limb(a: Pt?, b: Pt?, w: Double, c: Rgba) {
            if (a == null || b == null) return
            pt.prims += Polyline(floatArrayOf(a.x, a.y, b.x, b.y), c, max(1.2, w).toFloat(), round = true)
        }

        private fun seated(x: Double, y: Double, z0: Double, lk: Look, ln: Double, pv: PassengerView?, uniform: Uniform? = null) {
            val act = pv?.activity
            val slump = if (pv?.unwell == true) 0.12 else 0.0
            val sleeping = act == Activity.SLEEPING
            val tilt = if (sleeping) (if (stableHash(lk.shirt.toString()) % 2 == 0L) 0.06 else -0.06) else 0.0
            val h = p(x + 0.06 + slump + ln, y + slump * 0.6 + tilt, z0 + 1.2 - slump - ln * 0.3 - if (sleeping) 0.03 else 0.0) ?: return
            val r = pr.scale(h.depth) * if (pv?.assist == Assist.UMNR) 0.095 else 0.12
            val sx = x + 0.1 + ln * 0.85; val sz = z0 + 0.98 - ln * 0.22
            val s1 = p(sx, y - 0.22, sz); val s2 = p(sx, y + 0.22, sz)
            val h1 = p(x + 0.06, y - 0.17, z0 + 0.5); val h2 = p(x + 0.06, y + 0.17, z0 + 0.5)
            val t1 = p(sx - 0.15, y - 0.22, sz); val t2 = p(sx - 0.15, y + 0.22, sz)
            val lod = lowDetail || r < 2.6
            val front = frontFacing(x)
            if (!lod) pt.poly(listOf(h1, h2, p(x - 0.34, y + 0.14, z0 + 0.53), p(x - 0.34, y - 0.14, z0 + 0.53)), lk.legs)
            pt.poly(listOf(s1, s2, h2, h1), lk.shirt)
            pt.poly(listOf(t1, t2, s2, s1), lk.shirt.lighten(0.15))
            if (!lod) {
                val w = r * 0.46; val arm = lk.shirt.shade(0.86)
                limb(p(sx - 0.02, y, sz - 0.02), p(x + 0.07 + ln, y + tilt * 0.5, z0 + 1.1 - ln * 0.3), r * 0.7, lk.skin)
                for (sg in listOf(-1.0, 1.0)) {
                    val sh = if (sg < 0) s1 else s2
                    if (pv?.help != null && sg > 0) {
                        val up = p(x + 0.04, y + 0.27, z0 + 1.5)
                        limb(sh, up, w, arm); if (up != null) pt.disc(up, r * 0.32, lk.skin)
                        continue
                    }
                    val el = p(x + 0.03 + ln * 0.3, y + sg * 0.25, z0 + 0.7)
                    val hd = when (act) {
                        Activity.READING -> p(x - 0.17 + ln * 0.4, y + sg * 0.09, z0 + 0.86)
                        Activity.EATING, Activity.LAPTOP -> p(x - 0.3, y + sg * 0.12, z0 + 0.74)
                        Activity.PHONE -> if (sg > 0) p(x - 0.12 + ln * 0.5, y + 0.06, z0 + 1.0) else p(x - 0.17, y - 0.12, z0 + 0.6)
                        else -> p(x - 0.17, y + sg * 0.12, z0 + 0.6)
                    }
                    limb(sh, el, w, arm); limb(el, hd, w * 0.9, arm)
                    if (hd != null) pt.disc(hd, r * 0.2, lk.skin)
                }
                if (act == Activity.READING && front) {
                    val bx = x - 0.2 + ln * 0.4
                    pt.poly(listOf(p(bx, y - 0.11, z0 + 0.8), p(bx, y + 0.11, z0 + 0.8), p(bx + 0.06, y + 0.11, z0 + 0.98), p(bx + 0.06, y - 0.11, z0 + 0.98)), Rgba(239, 233, 220))
                }
                if (act == Activity.PHONE && front) p(x - 0.14 + ln * 0.5, y + 0.06, z0 + 1.03)?.let { pt.disc(it, r * 0.22, Rgba(191, 227, 255)) }
                if (sleeping) {
                    val bl = BLANKETS[(stableHash(lk.shirt.toString() + lk.hair) % BLANKETS.size).toInt()]
                    pt.poly(listOf(p(sx - 0.05, y - 0.22, sz - 0.17), p(sx - 0.05, y + 0.22, sz - 0.17), p(x - 0.37, y + 0.25, z0 + 0.6), p(x - 0.37, y - 0.25, z0 + 0.6)), bl)
                    pt.poly(listOf(p(x - 0.37, y - 0.25, z0 + 0.6), p(x - 0.37, y + 0.25, z0 + 0.6), p(x - 0.41, y + 0.24, z0 + 0.3), p(x - 0.41, y - 0.24, z0 + 0.3)), bl.shade(0.78))
                }
                if (uniform != null) pt.poly(listOf(p(x + 0.02, y - 0.07, z0 + 1.02), p(x + 0.02, y + 0.07, z0 + 1.02), p(x - 0.02, y, z0 + 0.86)), uniform.accent)
            }
            head(h, max(1.6, r), lk, front && !lod, closed = sleeping, bun = uniform?.female == true)
            if (!lod && act == Activity.WATCHING) for (sg in listOf(-1, 1)) pt.disc(Pt((h.x + sg * r * 1.02).toFloat(), (h.y + r * 0.1).toFloat(), h.depth), r * 0.3, Rgba(27, 31, 38))
        }

        private fun lying(xh: Double, xf: Double, y: Double, z: Double, lk: Look) {
            val h = p(xh, y, z + 0.12) ?: return
            val r = pr.scale(h.depth) * 0.12
            val bl = BLANKETS[(stableHash(lk.shirt.toString() + lk.hair) % BLANKETS.size).toInt()]
            pt.poly(listOf(p(xh + 0.12, y - 0.2, z + 0.02), p(xh + 0.12, y + 0.2, z + 0.02), p(xh - 0.14, y + 0.2, z + 0.05), p(xh - 0.14, y - 0.2, z + 0.05)), Rgba(230, 234, 240))
            pt.poly(listOf(p(xh - 0.14, y - 0.23, z + 0.1), p(xh - 0.14, y + 0.23, z + 0.1), p(xf, y + 0.21, z + 0.13), p(xf, y - 0.21, z + 0.13)), bl)
            head(h, max(1.6, r), lk, true, closed = true)
        }

        /** Standing figure; facing -1 = towards the nose, 1 = towards the tail; [walk] is the stride phase. */
        private fun standing(x: Double, y: Double, z0: Double, lk: Look, walk: Double?, facing: Int, ring: Rgba?, uniform: Uniform? = null, wave: Boolean = false) {
            val h = p(x, y, z0 + 1.6) ?: return
            val r = pr.scale(h.depth) * 0.115
            val lod = lowDetail || r < 2.4
            val sw = if (walk != null) sin(walk) * 0.16 else 0.0
            val f = facing.toDouble()
            val front = (if (f < 0) pr.cx < x else pr.cx > x) && camera.ph < 1.15
            if (ring != null) pt.line((0..16).map { k -> val a = k / 16.0 * 2 * PI; p(x + cos(a) * 0.34, y + sin(a) * 0.34, z0 + 0.02) }, ring, 3f)
            val hip1 = p(x, y - 0.12, z0 + 0.88); val hip2 = p(x, y + 0.12, z0 + 0.88)
            val sh1 = p(x, y - 0.21, z0 + 1.4); val sh2 = p(x, y + 0.21, z0 + 1.4)
            val lw = r * 0.62
            if (uniform?.female == true) {
                pt.poly(listOf(hip1, hip2, p(x, y + 0.17, z0 + 0.5), p(x, y - 0.17, z0 + 0.5)), lk.legs)
                limb(p(x, y - 0.08, z0 + 0.5), p(x + sw * f, y - 0.08, z0 + 0.04), lw * 0.8, Rgba(58, 47, 42))
                limb(p(x, y + 0.08, z0 + 0.5), p(x - sw * f, y + 0.08, z0 + 0.04), lw * 0.8, Rgba(58, 47, 42))
            } else {
                limb(p(x, y - 0.08, z0 + 0.86), p(x + sw * f, y - 0.08, z0 + 0.04), lw, lk.legs)
                limb(p(x, y + 0.08, z0 + 0.86), p(x - sw * f, y + 0.08, z0 + 0.04), lw, lk.legs)
            }
            pt.poly(listOf(sh1, sh2, hip2, hip1), lk.shirt)
            pt.poly(listOf(p(x - 0.1, y - 0.21, z0 + 1.4), p(x - 0.1, y + 0.21, z0 + 1.4), sh2, sh1), lk.shirt.lighten(0.15))
            if (!lod) {
                if (wave) limb(sh2, p(x, y + 0.3, z0 + 2.0 + sin(t * 6) * 0.08), lw * 0.8, lk.shirt)
                else limb(sh2, p(x - sw * f * 0.8, y + 0.25, z0 + 0.9), lw * 0.8, lk.shirt.shade(0.9))
                limb(sh1, p(x + sw * f * 0.8, y - 0.25, z0 + 0.9), lw * 0.8, lk.shirt.shade(0.9))
                if (uniform != null) pt.poly(listOf(p(x, y - 0.08, z0 + 1.42), p(x, y + 0.08, z0 + 1.42), p(x, y, z0 + if (uniform.female) 1.28 else 1.1)), uniform.accent)
            }
            head(h, max(1.6, r), lk, front && !lod, bun = uniform?.female == true)
        }

        // ---------------------------------------------------------------- lavatories, carts, people on their feet
        private fun lavatories() {
            for (lv in s.lavatories) {
                val b = LAV_BOX[lv.id] ?: continue
                val lx = (b[0] + b[1]) / 2; val ly = (b[2] + b[3]) / 2
                val pc = p(lx, ly, FLOOR + 1) ?: continue
                val alerts = s.alerts.filter { it.place.lavatory == lv.id && it.status != AlertStatus.RESOLVED }
                val vacant = !lv.occupied && alerts.isEmpty()
                val c = when {
                    alerts.any { it.severity == Severity.WARNING } -> WARN
                    alerts.isNotEmpty() -> CAUT
                    lv.occupied -> CYAN
                    else -> Rgba(86, 101, 122)
                }
                val pulse = if (vacant) 0.22 else 0.34 + 0.12 * sin(t * 4)
                items += Item(pc.depth) {
                    if (lv.occupied && showPeople) {
                        val lk = lookOf("lav${lv.id}${lv.visits}")
                        if (lv.still) seated(lx + 0.15, ly, FLOOR, lk, 0.0, null)
                        else standing(lx + sin(t * 1.3 + lx) * 0.08, ly, FLOOR, lk, null, -1, null)
                    }
                    pt.box(b[0], b[1], b[2], b[3], FLOOR, FLOOR + 2.05, c.alpha(pulse.toFloat()), if (vacant) Rgba(160, 185, 210, 0.35f) else c.alpha(0.95f))
                    if (!vacant) pt.label(p(lx, ly, FLOOR + 2.4), labels.lavatory(lv.id), if (vacant) Rgba(139, 152, 170) else c, 11f)
                }
            }
        }

        private fun carts() {
            for (cv in s.carts) {
                if (!cv.inAisle) continue
                val pc = p(cv.x, cv.y, FLOOR + 0.5) ?: continue
                val loose = maxTurb >= TurbulenceLevel.MODERATE.ordinal && !cv.braked
                val c = when {
                    loose -> WARN
                    cv.braked -> CAUT
                    cv.returning -> CYAN
                    else -> Rgba(196, 206, 220)
                }
                items += Item(pc.depth) {
                    pt.box(cv.x - 0.22, cv.x + 0.22, cv.y - 0.16, cv.y + 0.16, FLOOR, FLOOR + 1.02, c, Rgba(160, 185, 210, 0.5f))
                    pt.label(p(cv.x, cv.y, FLOOR + 1.5), cv.id, c, 10f)
                }
            }
        }

        private fun people() {
            if (!showPeople) {
                for (cv in s.crew) {
                    val pc = p(cv.x, cv.y, FLOOR + 0.8) ?: continue
                    items += Item(pc.depth) { pt.box(cv.x - 0.14, cv.x + 0.14, cv.y - 0.14, cv.y + 0.14, FLOOR, FLOOR + if (cv.seated) 0.85 else 1.45, if (cv.seated) OK else CYAN, Rgba(160, 185, 210, 0.55f)) }
                }
                return
            }
            if (evac == null) for (pv in s.passengers) {
                if (pv.occupied || pv.gone) continue
                val st = A350.seat(pv.seat)
                val ay = when (st.cabinClass) { CabinClass.BUSINESS -> 1.0; CabinClass.PREMIUM -> 1.32; else -> 0.95 }
                val x = st.x - 0.25; val y = (if (st.y <= 0) -1 else 1) * ay
                val pp = p(x, y, FLOOR + 0.9) ?: continue
                items += Item(pp.depth) { standing(x, y, FLOOR, lookOf(pv.seat.toString()), null, -1, null) }
            }
            for (cv in s.crew) {
                val last = crewLast[cv.id]
                val vx = if (last != null && dt > 0) (cv.x - last[0]) / dt else 0.0
                val vy = if (last != null && dt > 0) (cv.y - last[1]) / dt else 0.0
                crewLast[cv.id] = doubleArrayOf(cv.x, cv.y)
                val moving = abs(vx) + abs(vy) > 0.15
                val ring = when {
                    cv.seated -> OK
                    evac != null -> WARN
                    maxTurb >= TurbulenceLevel.MODERATE.ordinal -> CAUT
                    moving -> Rgba(140, 200, 255)
                    else -> CYAN
                }
                val pc = p(cv.x, cv.y, FLOOR + 0.8) ?: continue
                val uni = Uniform(female = cv.id.startsWith("L"), accent = if (cv.id == "L1") Rgba(230, 192, 96) else Rgba(224, 72, 72))
                val lk = Look(skin = lookOf("crew${cv.id}").skin, hair = HAIR[(stableHash(cv.id) % 4).toInt()], shirt = Rgba(47, 84, 144), legs = Rgba(31, 53, 96), long = false)
                items += Item(pc.depth - 0.01) {
                    if (cv.seated) seated(cv.x, cv.y, FLOOR, lk, 0.0, null, uni)
                    else standing(cv.x, cv.y, FLOOR, lk, if (moving) t * 7 + (stableHash(cv.id) % 7) else null, if (vx > 0.05) 1 else -1, ring, uni, wave = evac != null)
                    if (camera.zoom > 1.4 || maxTurb >= TurbulenceLevel.MODERATE.ordinal || evac != null) pt.label(p(cv.x, cv.y, FLOOR + 2.05), cv.id, ring, 10f)
                }
            }
            if (evac != null) for (e in evac.people) {
                if (e.out) continue
                val pc = p(e.x, e.y, FLOOR + 0.9) ?: continue
                val door = A350.doors.firstOrNull { it.id == e.door }
                val ring = DOORS[e.door] ?: OK
                val key = e.seat?.toString() ?: "${e.x}${e.y}"
                items += Item(pc.depth) {
                    standing(e.x, e.y, FLOOR, lookOf(key), t * 8 + (stableHash(key) % 11), if (door != null && door.x > e.x) 1 else -1, ring)
                }
            }
        }

        // ---------------------------------------------------------------- alerts
        private fun beams() {
            val seen = HashSet<String>()
            for (a in s.alerts) {
                if (a.status == AlertStatus.RESOLVED) continue
                val pl = a.place
                val (x, y, top, text) = when {
                    pl.seat != null -> {
                        val st = A350.seatOrNull(pl.seat) ?: continue
                        Quad(st.x, st.y, FLOOR + BACK.getValue(st.cabinClass), pl.seat.toString())
                    }
                    pl.lavatory != null -> {
                        val b = LAV_BOX[pl.lavatory] ?: continue
                        Quad((b[0] + b[1]) / 2, (b[2] + b[3]) / 2, FLOOR + 2.05, labels.lavatory(pl.lavatory))
                    }
                    pl.door != null -> {
                        val d = A350.doors.firstOrNull { it.id == pl.door } ?: continue
                        Quad(d.x, d.side.sign * 2.6, FLOOR + 1.95, d.id)
                    }
                    else -> continue
                }
                if (!seen.add(text)) continue
                val c = when {
                    a.type == AlertType.MEDICAL || a.type == AlertType.ASSISTANCE -> CALL
                    a.severity == Severity.WARNING -> WARN
                    else -> CAUT
                }
                for (k in 0 until 2) {
                    val ph = ((t * (if (c == WARN) 0.9 else 0.6) + k * 0.5 + x * 0.13) % 1.0)
                    val rr = 0.35 + ph * 1.8
                    pt.line((0..24).map { j -> val an = j / 24.0 * 2 * PI; p(x + cos(an) * rr, y + sin(an) * rr, FLOOR + 0.02) }, c.alpha(((1 - ph) * 0.8).toFloat()), 1.6f)
                }
                val a0 = p(x, y, top); val a1 = p(x, y, 4.4)
                if (a0 != null && a1 != null) {
                    val pulse = 0.75 + 0.25 * sin(t * 6 + x)
                    pt.prims += Beam(a0.x, a0.y, a1.x, a1.y, c.alpha(0.25f), (9 * pulse).toFloat())
                    pt.prims += Beam(a0.x, a0.y, a1.x, a1.y, c, 2.4f)
                }
                pt.label(p(x, y, 3.6), text, c, 12f)
            }
        }

        private fun classLabels() {
            for (cls in CabinClass.entries) {
                val rows = A350.rows.filter { A350.section(it).cabinClass == cls }
                if (rows.isEmpty()) continue
                val first = A350.seats.first { it.id.row == rows.first() }.x
                val last = A350.seats.last { it.id.row == rows.last() }.x
                val x = if (cls == CabinClass.ECONOMY) first + 3 else (first + last) / 2
                pt.label(p(x, if (cls == CabinClass.PREMIUM) 6.4 else -6.4, FLOOR - 0.4), "${labels.cabinClass(cls)} ${cls.configuration}", Rgba(139, 152, 170), 11f)
            }
        }

        private fun depthOf(x: Double, y: Double, z: Double) = p(x, y, z)?.depth ?: Double.MAX_VALUE
    }

    private class Item(val depth: Double, val draw: () -> Unit)
    private class Part(val order: Int, val dist: Double, val f: () -> Unit)
    private data class Quad(val x: Double, val y: Double, val top: Double, val text: String)
    private class Uniform(val female: Boolean, val accent: Rgba)

    class Look(val skin: Rgba, val hair: Rgba, val shirt: Rgba, val legs: Rgba, val long: Boolean)

    private class SeatGeometry(val pan: Double, val l: Double, val t: Double, val th0: Double, val thR: Double, val hr: Double, val arm: Double, val screen: Pair<Double, Double>)

    companion object {
        val OK = Rgba(61, 220, 132)
        val WARN = Rgba(255, 77, 79)
        val CAUT = Rgba(255, 176, 32)
        val CALL = Rgba(76, 141, 255)
        val CYAN = Rgba(56, 198, 224)
        private val FASTENED = Rgba(38, 150, 96)
        private val CAUT_SEAT = Rgba(196, 146, 44)
        private val AWAY = Rgba(64, 78, 100)
        private val EMPTY = Rgba(30, 38, 50)
        private val TURB = arrayOf(null, Rgba(29, 106, 128), Rgba(43, 183, 214), Rgba(180, 124, 255))
        private val BOUNCE = doubleArrayOf(0.0, 0.02, 0.055, 0.11)

        val DOORS = mapOf(
            "L1" to Rgba.hex(0x4C8DFF), "L2" to Rgba.hex(0x38C6E0), "L3" to Rgba.hex(0x3DDC84), "L4" to Rgba.hex(0xF0C84A),
            "R1" to Rgba.hex(0xB48CFF), "R2" to Rgba.hex(0xFF8A5C), "R3" to Rgba.hex(0xFF6FAE), "R4" to Rgba.hex(0xA7E36A),
        )

        private val ACTIVITY = mapOf(
            Activity.WATCHING to Rgba.hex(0x4C8DFF), Activity.SLEEPING to Rgba.hex(0x966EE6), Activity.READING to Rgba.hex(0xEBB946),
            Activity.EATING to Rgba.hex(0x46C882), Activity.LAPTOP to Rgba.hex(0x38C6E0), Activity.PHONE to Rgba.hex(0xEB78AF),
            Activity.RESTING to Rgba.hex(0x808C9E), Activity.AWAY to Rgba.hex(0x2C3440),
        )

        private val SG = mapOf(
            CabinClass.BUSINESS to SeatGeometry(0.46, 0.72, 0.13, 0.16, 0.55, 0.0, 0.0, 0.22 to 0.17),
            CabinClass.PREMIUM to SeatGeometry(0.46, 0.66, 0.11, 0.14, 0.42, 0.2, 0.045, 0.13 to 0.1),
            CabinClass.ECONOMY to SeatGeometry(0.46, 0.6, 0.075, 0.12, 0.3, 0.2, 0.025, 0.11 to 0.085),
        )
        private val WIDTH = mapOf(CabinClass.BUSINESS to 0.78, CabinClass.PREMIUM to 0.5, CabinClass.ECONOMY to 0.44)
        private val BACK = mapOf(CabinClass.BUSINESS to 1.18, CabinClass.PREMIUM to 1.1, CabinClass.ECONOMY to 1.05)

        private val GALLEYS = arrayOf(doubleArrayOf(1.0, 2.15, -1.3, 1.3), doubleArrayOf(16.35, 17.35, -1.3, 1.3), doubleArrayOf(49.55, 50.55, -1.25, 1.25))
        private val LAV_BOX = mapOf(
            'A' to doubleArrayOf(1.0, 2.15, -2.55, -1.45), 'B' to doubleArrayOf(1.0, 2.15, 1.45, 2.55),
            'C' to doubleArrayOf(16.35, 17.35, -2.55, -1.45), 'D' to doubleArrayOf(16.35, 17.35, 1.45, 2.55),
            'E' to doubleArrayOf(31.85, 32.85, -1.15, -0.05), 'F' to doubleArrayOf(31.85, 32.85, 0.05, 1.15),
            'G' to doubleArrayOf(49.55, 50.55, -2.45, -1.4), 'H' to doubleArrayOf(49.55, 50.55, 1.4, 2.45),
        )

        private val SKIN = listOf(0xF2CBA8, 0xE3B089, 0xC98F63, 0x9C6A45, 0x6B4630).map { Rgba.hex(it) }
        private val HAIR = listOf(0x17130F, 0x2B1D14, 0x4A3222, 0x7A5534, 0xC9A66B, 0xA7A7A7, 0xD8D2C4).map { Rgba.hex(it) }
        private val SHIRT = listOf(0x5B7FA6, 0x7C925C, 0xA65D5D, 0x8A7BB0, 0xC8B48C, 0x5C6876, 0xB4784A, 0x4F8F8A, 0xD6DAE0, 0x2F3A48, 0xC26B8A, 0xE0A04A).map { Rgba.hex(it) }
        private val LEGS = listOf(0x2D3C55, 0x3A3A3A, 0x5A5048, 0x24324A).map { Rgba.hex(it) }
        private val FILM = listOf(0x3A6EA5, 0xA5523A, 0x3AA57A, 0x7A3AA5, 0xA58B3A, 0x3A8FA5).map { Rgba.hex(it) }
        private val BLANKETS = listOf(0x34507E, 0x7A3F52, 0x3F6B55, 0x566A86, 0x5D4C7F).map { Rgba.hex(it) }
        private val looks = HashMap<String, Look>()

        /** A stable look per person, so the same passenger always wears the same clothes. */
        fun lookOf(key: String): Look = looks.getOrPut(key) {
            val h = stableHash(key)
            Look(
                skin = SKIN[(h % SKIN.size).toInt()],
                hair = HAIR[((h ushr 4) % HAIR.size).toInt()],
                shirt = SHIRT[((h ushr 9) % SHIRT.size).toInt()],
                legs = LEGS[((h ushr 14) % LEGS.size).toInt()],
                long = (h ushr 17) % 3 == 0L,
            )
        }

        private fun sq(v: Double) = v * v
        private fun pow(a: Double, b: Double) = kotlin.math.exp(b * kotlin.math.ln(a.coerceAtLeast(1e-12)))
    }
}
