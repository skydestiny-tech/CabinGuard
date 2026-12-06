package io.github.cabinguard.core

import io.github.cabinguard.core.demo.Chapter
import io.github.cabinguard.core.demo.DemoFlight
import io.github.cabinguard.core.demo.FlightPhase
import io.github.cabinguard.core.flight.FlightModel
import io.github.cabinguard.core.flight.GearState
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FlightModelTest {
    private fun run(model: FlightModel, from: Double, to: Double, phase: FlightPhase, ft: (Double) -> Double, turb: Int = 0): List<Double> {
        val alts = mutableListOf<Double>()
        var t = from
        while (t < to) { model.step(t, 0.1, phase, ft(t), turb); alts += model.data.altitudeFt; t += 0.1 }
        return alts
    }

    @Test
    fun cruiseAltitudeMovesButHoldsWithinAFewTensOfFeet() {
        val m = FlightModel()
        val alts = run(m, 0.0, 40.0, FlightPhase.CRUISE, { 39_000.0 })
        assertTrue(alts.maxOrNull()!! - alts.minOrNull()!! > 20, "altitude should not be frozen")
        assertTrue(alts.all { abs(it - 39_000) < 60 }, "altitude hold stays near FL390")
        assertTrue(FlightModel.isLevel(m.data.verticalSpeedFpm))
    }

    @Test
    fun turbulenceKnocksTheAltitudeAbout() {
        val calm = run(FlightModel(), 0.0, 20.0, FlightPhase.CRUISE, { 39_000.0 }, 0)
        val rough = run(FlightModel(), 0.0, 20.0, FlightPhase.CRUISE, { 39_000.0 }, 2)
        assertTrue((rough.maxOrNull()!! - rough.minOrNull()!!) > 2 * (calm.maxOrNull()!! - calm.minOrNull()!!))
    }

    @Test
    fun enginesDifferSpoolAndStopAtTheGate() {
        val m = FlightModel()
        run(m, 0.0, 10.0, FlightPhase.CRUISE, { 39_000.0 })
        val (e1, e2) = m.data.n1
        assertTrue(abs(e1 - 84) < 1.5 && e1 != e2)
        m.step(10.0, 0.1, FlightPhase.DESCENT, 38_000.0, 0)
        assertTrue(m.data.n1[0] > 70, "spools down gradually, not in one step")
        run(m, 10.1, 30.0, FlightPhase.PARKED, { 0.0 })
        assertTrue(m.data.n1.all { it < 1 })
    }

    @Test
    fun gearTravelsOnTheApproach() {
        val m = FlightModel()
        m.step(0.0, 0.1, FlightPhase.APPROACH, 8_000.0, 0)
        assertEquals(GearState.UP, m.data.gear)
        m.step(1.0, 0.1, FlightPhase.APPROACH, 4_500.0, 0)
        assertEquals(GearState.TRANSIT, m.data.gear)
        m.step(6.0, 0.1, FlightPhase.APPROACH, 2_500.0, 0)
        assertEquals(GearState.DOWN, m.data.gear)
    }

    @Test
    fun demoFlightPublishesMovingInstruments() {
        val a = DemoFlight(); val b = DemoFlight()
        a.jumpTo(Chapter.PHONE_HEAT); b.jumpTo(Chapter.PHONE_HEAT)
        val seen = mutableSetOf<Int>()
        repeat(60) { a.advance(500); b.advance(500); seen += a.snapshot().altitudeFt; assertEquals(a.snapshot().flight, b.snapshot().flight) }
        assertTrue(seen.size > 10, "altitude changes over thirty seconds of cruise")
        a.jumpTo(Chapter.LANDING)
        a.advance(3_000)
        assertTrue(a.snapshot().flight.verticalSpeedFpm < -1_000, "descending")
        assertTrue(a.snapshot().flight.cabinAltitudeFt < 6_100)
    }
}
