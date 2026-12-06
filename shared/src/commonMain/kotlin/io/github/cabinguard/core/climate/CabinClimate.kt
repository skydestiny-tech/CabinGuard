package io.github.cabinguard.core.climate

import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.CabinZone
import io.github.cabinguard.core.demo.DemoSnapshot
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** One zone's air, as the zone sensors report it. */
data class ZoneClimate(val zone: CabinZone, val temperatureC: Double, val humidityPct: Int, val co2Ppm: Int, val passengers: Int) {
    val comfortable: Boolean get() = temperatureC in COMFORT_MIN..COMFORT_MAX && co2Ppm < CO2_LIMIT

    companion object {
        const val COMFORT_MIN = 21.0
        const val COMFORT_MAX = 25.0
        const val CO2_LIMIT = 1_500
    }
}

/** The whole cabin: three zones plus the pressure altitude the passengers' phone barometers agree on. */
data class CabinAir(val zones: List<ZoneClimate>, val cabinAltitudeFt: Int, val barometers: Int)

/**
 * Simulated zone sensors for the demo: temperature rises a little with the number of people in a zone,
 * humidity and CO₂ follow occupancy, and the cabin altitude follows the A350's pressurisation schedule.
 */
object CabinClimate {
    private val base = mapOf(CabinZone.FORWARD to 22.3, CabinZone.MID to 23.3, CabinZone.AFT to 23.4)

    /** Cabin altitude in feet: about 6,000 ft at cruise, the airfield on the ground. */
    fun cabinAltitude(aircraftFt: Int): Int = if (aircraftFt <= 0) 0 else min(6_000.0, aircraftFt * 0.154).roundToInt()

    /** Which way a zone's temperature is drifting: 1 warming, -1 cooling, 0 steady. */
    fun trend(nowMs: Long, zone: CabinZone): Int {
        val slope = cos(nowMs / 45_000.0 + zone.ordinal * 1.7)
        return when {
            slope > 0.5 -> 1
            slope < -0.5 -> -1
            else -> 0
        }
    }

    fun of(s: DemoSnapshot): CabinAir {
        val airborne = s.phase.airborne
        val zones = CabinZone.entries.map { z ->
            val people = s.passengers.count { it.occupied && !it.gone && A350.zoneOf(it.seat) == z }
            val wobble = 0.15 * sin(s.nowMs / 45_000.0 + z.ordinal * 1.7)
            val temp = base.getValue(z) + 0.004 * (people - 85) + wobble
            val humidity = if (airborne) 12 + people / 25 else 34 + people / 30
            val co2 = 520 + people * 4
            ZoneClimate(z, (temp * 10).roundToInt() / 10.0, humidity, co2, people)
        }
        return CabinAir(zones, s.flight.cabinAltitudeFt.roundToInt(), s.passengers.count { it.sharing && !it.gone })
    }
}
