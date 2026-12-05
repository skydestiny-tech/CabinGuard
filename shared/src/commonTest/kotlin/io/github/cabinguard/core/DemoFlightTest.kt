package io.github.cabinguard.core

import io.github.cabinguard.core.alerts.AlertType
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.belongings.LeftState
import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.demo.Chapter
import io.github.cabinguard.core.demo.DemoFlight
import io.github.cabinguard.core.demo.DemoSnapshot
import io.github.cabinguard.core.demo.FlightPhase
import io.github.cabinguard.core.demo.HelpKind
import io.github.cabinguard.core.secure.SecureKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Plays the whole demo flight headless and checks that the safety rules do what the story says. */
class DemoFlightTest {
    private val flight = DemoFlight()

    private fun at(seconds: Double): DemoSnapshot {
        flight.advance((seconds * 1000).toLong() - flight.nowMs)
        return flight.snapshot()
    }

    @Test
    fun theWholeFlightPlaysAsTheStorySays() {
        // a phone heats up: caught by the trend while still below 45 °C, then escalates
        val s20 = at(22.0)
        val heat = s20.alerts.single { it.type == AlertType.DEVICE_OVERHEAT }
        assertEquals(Severity.CAUTION, heat.severity)
        assertTrue(heat.value!! < 45.0)
        assertEquals(Severity.WARNING, at(38.0).alerts.single { it.type == AlertType.DEVICE_OVERHEAT }.severity)
        assertTrue(at(43.0).alerts.none { it.type == AlertType.DEVICE_OVERHEAT })

        // turbulence: the cabin is secure before the bumps, the phones agree in every zone
        val s66 = at(67.0)
        assertNotNull(s66.turbulence.secureAheadS)
        assertTrue(s66.turbulence.secureAheadS!! > 0)
        assertEquals(3, at(76.0).alerts.count { it.type == AlertType.TURBULENCE })
        assertTrue(at(95.0).alerts.none { it.type == AlertType.TURBULENCE })

        // nobody moving in an unlocked lavatory
        assertTrue(at(110.0).alerts.any { it.type == AlertType.LAV_NO_MOVEMENT && it.place.lavatory == 'E' })

        // medical call: the nearest volunteer is suggested
        val med = at(123.0).alerts.single { it.type == AlertType.MEDICAL }
        assertTrue(med.items.isNotEmpty())

        // landing: all eight zones reported on the phones, then the purser, before touchdown
        val s176 = at(176.0)
        val round = assertNotNull(s176.secure)
        assertEquals(SecureKind.BEFORE_LANDING, round.kind)
        assertEquals(Crew.members.size, round.reported.size)
        assertNotNull(round.cabinReadyAtMs)

        // deplaning: items left behind are traced and mostly handed back
        val s243 = at(243.0)
        assertTrue(s243.left.isNotEmpty())
        assertTrue(s243.left.any { it.state == LeftState.RETURNED })
        assertTrue(s243.left.all { it.state != LeftState.LEFT || it.collected })
        assertTrue(s243.passengers.all { it.gone })

        // next flight: cabin secure before take-off, including the safety equipment
        val s255 = at(255.0)
        assertNotNull(s255.secure?.cabinReadyAtMs)

        // rejected take-off and evacuation with the right doors blocked
        val s266 = at(266.0)
        assertEquals(FlightPhase.STOPPED, s266.phase)
        val plan = assertNotNull(s266.evacPlan)
        assertTrue(plan.ours.seconds < plan.results.maxOf { it.seconds })
        var s = at(270.0)
        assertNotNull(s.evacuation)
        while (s.evacuation?.finishedS == null && flight.nowMs < 420_000) s = at(flight.nowMs / 1000.0 + 5)
        val ev = assertNotNull(s.evacuation)
        val done = assertNotNull(ev.finishedS)
        assertTrue(done < 110.0, "evacuation took $done s")
        assertEquals(ev.total, ev.out)
        assertTrue(ev.perDoor.filterKeys { it.startsWith("R") }.values.all { it == 0 })

        // the report has what the ground teams need
        val rep = s.report
        assertTrue(rep.incidents.isNotEmpty())
        assertTrue(rep.turbulence.single().secureAheadS!! > 0)
        assertTrue(rep.cleaning.isNotEmpty())
    }

    @Test
    fun aZoneCannotBeReportedWhileABeltIsOpen() {
        flight.jumpTo(Chapter.LANDING)
        at(155.0)
        val open = flight.snapshot().secure!!.checklists.entries.first { (_, lines) -> lines.any { !it.ok } }.key
        assertFalse(flight.reportZone(open))
    }

    @Test
    fun aPassengerCanCallForHelpFromTheApp() {
        val seat = flight.snapshot().passengers.first { it.occupied }.seat
        flight.requestHelp(seat, HelpKind.OTHER)
        flight.advance(200)
        assertTrue(flight.snapshot().alerts.any { it.type == AlertType.ASSISTANCE && it.place.seat == seat })
    }

    @Test
    fun jumpingToAChapterLandsAtItsStart() {
        flight.jumpTo(Chapter.EVACUATION)
        assertEquals(Chapter.EVACUATION, flight.chapter)
    }
}
