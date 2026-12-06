package io.github.cabinguard.core.flight

import io.github.cabinguard.core.demo.FlightPhase
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class GearState { UP, TRANSIT, DOWN }

/**
 * What the aircraft's own systems report at one moment, as the cabin system would read it from the avionics bus.
 * Vertical speed, rates and speeds are in real-world units even though the demo compresses flight time.
 */
data class FlightData(
    val altitudeFt: Double,
    val verticalSpeedFpm: Double,
    /** N1 of engine 1 and engine 2, percent. */
    val n1: List<Double>,
    val reverseThrust: Boolean,
    val mach: Double?,
    val groundSpeedKt: Double,
    val outsideAirC: Double,
    val cabinAltitudeFt: Double,
    val cabinRateFpm: Double,
    val gear: GearState,
) {
    companion object {
        val CRUISE = FlightData(39_000.0, 0.0, listOf(84.0, 84.2), false, 0.85, 488.0, -54.5, 6_006.0, 0.0, GearState.UP)
    }
}

/**
 * Turns the demo's scripted flight (phase and nominal altitude) into instrument values that move like a real
 * aircraft's: altitude hold that wanders by a few tens of feet and is knocked about in turbulence, engines that
 * spool between thrust settings and never read exactly the same, a cabin pressure that follows the schedule
 * with a lag, gear that takes a few seconds to travel. Smooth, deterministic functions of time, so every run
 * and every platform shows the same numbers and tests can check them.
 */
class FlightModel {
    private var n1a = 84.0
    private var n1b = 84.2
    private var cabin = 6_006.0
    private var gearMoveStartS: Double? = null
    private var gearDown = false
    private var lastPhase = FlightPhase.CRUISE
    private var phaseStartS = 0.0
    var data: FlightData = FlightData.CRUISE
        private set

    fun reset() {
        n1a = 84.0; n1b = 84.2; cabin = 6_006.0
        gearMoveStartS = null; gearDown = false
        lastPhase = FlightPhase.CRUISE; phaseStartS = 0.0
        data = FlightData.CRUISE
    }

    /**
     * Advances to demo time [tS]. [nominalFt] is the scripted altitude; [turbulence] is 0 for smooth air up to 3 for
     * severe, as the passengers' phones feel it.
     */
    fun step(tS: Double, dtS: Double, phase: FlightPhase, nominalFt: Double, turbulence: Int) {
        if (phase != lastPhase) { lastPhase = phase; phaseStartS = tS }
        val inPhase = tS - phaseStartS
        val bump = TURB_FT[turbulence.coerceIn(0, 3)]

        // Altitude: autopilot hold wander, plus turbulence; fades out close to the ground.
        val airborne = phase.airborne
        val fade = if (airborne) min(1.0, nominalFt / 3_000.0) else 0.0
        val hold = 28 * sin(tS / 7.3) + 14 * sin(tS / 2.9 + 1.1)
        val shake = bump * (sin(tS * 1.9) + 0.55 * sin(tS * 3.7 + 0.5))
        val altitude = if (airborne) max(0.0, nominalFt + (hold + shake) * fade) else 0.0
        // Its slope, in real feet per minute: demo seconds of wander count as twenty real seconds.
        val wanderFpm = ((28 / 7.3) * cos(tS / 7.3) + (14 / 2.9) * cos(tS / 2.9 + 1.1) +
            bump * (1.9 * cos(tS * 1.9) + 0.55 * 3.7 * cos(tS * 3.7 + 0.5))) * 3.0 * fade
        val baseFpm = when (phase) {
            FlightPhase.DESCENT -> -2_600.0
            FlightPhase.APPROACH -> if (nominalFt > 3_000) -1_400.0 else -750.0
            else -> 0.0
        }
        val vs = if (airborne) baseFpm + wanderFpm else 0.0

        // Gear: travels for four seconds once the approach is below 5,000 ft; down on the ground.
        val wantDown = !airborne || (phase == FlightPhase.APPROACH && nominalFt < 5_000)
        if (wantDown != gearDown && gearMoveStartS == null) gearMoveStartS = tS
        val moving = gearMoveStartS?.let { tS - it < GEAR_TRAVEL_S } ?: false
        if (!moving && gearMoveStartS != null) { gearDown = wantDown; gearMoveStartS = null }
        val gear = when {
            !airborne -> { gearDown = true; gearMoveStartS = null; GearState.DOWN }
            moving -> GearState.TRANSIT
            gearDown -> GearState.DOWN
            else -> GearState.UP
        }

        // Engines: a thrust target per phase, small autothrust hunting, the second engine slightly off the first,
        // and spool lag between settings.
        val reverse = (phase == FlightPhase.LANDING && inPhase < 4.0) || (phase == FlightPhase.REJECTED_TAKEOFF && inPhase < 3.0)
        val target = when (phase) {
            FlightPhase.CRUISE -> 84.0 + 0.22 * sin(tS * 0.9) + 0.09 * sin(tS * 2.3 + 0.4) + turbulence * 0.55 * sin(tS * 1.3)
            FlightPhase.DESCENT -> 31.5 + 0.3 * sin(tS * 0.7)
            FlightPhase.APPROACH -> (if (gear != GearState.UP) 59.0 else 54.0) + 1.6 * sin(tS * 0.6) + 0.5 * sin(tS * 1.7)
            FlightPhase.LANDING -> if (reverse) 71.0 else 26.0
            FlightPhase.TAXI_IN, FlightPhase.STOPPED -> 21.5 + 1.2 * max(0.0, sin(tS * 0.35))
            FlightPhase.PARKED -> 0.0
            FlightPhase.TAKEOFF_ROLL -> 96.4 + 0.15 * sin(tS * 3.0)
            FlightPhase.REJECTED_TAKEOFF -> if (reverse) 70.0 else 24.0
        }
        val k = 1 - exp(-dtS / SPOOL_S)
        n1a += (target - n1a) * k
        val offset = if (target > 1) 0.18 + 0.08 * sin(tS * 0.7 + 1.0) else 0.0
        n1b += (target + offset - n1b) * k

        // Speeds and outside air.
        val mach = when (phase) {
            FlightPhase.CRUISE -> 0.85 + 0.004 * sin(tS * 0.4) + 0.002 * turbulence * sin(tS * 2.1)
            FlightPhase.DESCENT -> 0.82 + 0.003 * sin(tS * 0.5)
            else -> null
        }
        val gs = when (phase) {
            FlightPhase.CRUISE -> 488 + 6 * sin(tS * 0.13) + 2 * sin(tS * 0.9)
            FlightPhase.DESCENT -> 470 - 30 * min(1.0, inPhase / 6)
            FlightPhase.APPROACH -> 150 + 100 * (nominalFt / 11_000).coerceIn(0.0, 1.0) + 3 * sin(tS * 0.8)
            FlightPhase.LANDING -> max(18.0, 140 - inPhase * 15)
            FlightPhase.TAXI_IN -> 15 + 3 * sin(tS * 0.5)
            FlightPhase.TAKEOFF_ROLL -> min(130.0, inPhase * 32)
            FlightPhase.REJECTED_TAKEOFF -> max(0.0, 128 - inPhase * 45)
            FlightPhase.PARKED, FlightPhase.STOPPED -> 0.0
        }
        val oat = max(-56.5, 15 - 1.98 * altitude / 1_000) + 2.0 + 0.4 * sin(tS * 0.21)

        // Cabin pressure follows the schedule (about 6,000 ft at FL390) with a lag; 0 at the airfield.
        val cabinTarget = if (airborne) min(6_000.0, altitude * 0.154) + 6 * sin(tS * 0.31) else 0.0
        val before = cabin
        cabin += (cabinTarget - cabin) * (1 - exp(-dtS / CABIN_LAG_S))
        val cabinRate = if (dtS > 0) (cabin - before) / dtS * 60 / 20.0 else 0.0

        data = FlightData(
            altitudeFt = altitude,
            verticalSpeedFpm = vs,
            n1 = listOf(n1a.coerceAtLeast(0.0), n1b.coerceAtLeast(0.0)),
            reverseThrust = reverse,
            mach = mach,
            groundSpeedKt = gs,
            outsideAirC = oat,
            cabinAltitudeFt = cabin,
            cabinRateFpm = cabinRate,
            gear = gear,
        )
    }

    companion object {
        /** Height of the turbulence bumps, feet, for smooth air, light, moderate and severe. */
        private val TURB_FT = doubleArrayOf(0.0, 40.0, 120.0, 260.0)
        private const val GEAR_TRAVEL_S = 4.0
        private const val SPOOL_S = 1.6
        private const val CABIN_LAG_S = 4.0

        /** Vertical speed within this many feet per minute counts as level flight. */
        const val LEVEL_FPM = 150.0

        fun isLevel(vsFpm: Double): Boolean = abs(vsFpm) < LEVEL_FPM
    }
}
