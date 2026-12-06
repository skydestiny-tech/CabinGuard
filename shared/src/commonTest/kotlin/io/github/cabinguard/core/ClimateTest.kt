package io.github.cabinguard.core

import io.github.cabinguard.core.cabin.CabinZone
import io.github.cabinguard.core.climate.CabinClimate
import io.github.cabinguard.core.demo.Chapter
import io.github.cabinguard.core.demo.DemoFlight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ClimateTest {
    @Test
    fun cabinAltitudeFollowsPressurisationSchedule() {
        assertEquals(0, CabinClimate.cabinAltitude(0))
        assertEquals(6_000, CabinClimate.cabinAltitude(41_000))
        assertTrue(CabinClimate.cabinAltitude(10_000) in 1_000..2_000)
    }

    @Test
    fun cruiseCabinIsComfortableInEveryZone() {
        val flight = DemoFlight()
        flight.jumpTo(Chapter.PHONE_HEAT)
        val air = CabinClimate.of(flight.snapshot())
        assertEquals(CabinZone.entries.toList(), air.zones.map { it.zone })
        assertTrue(air.zones.all { it.comfortable }, air.zones.toString())
        assertTrue(air.zones.sumOf { it.passengers } > 200)
        assertTrue(air.barometers > 0)
    }
}
