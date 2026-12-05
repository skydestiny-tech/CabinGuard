package io.github.cabinguard.core

import io.github.cabinguard.core.alerts.AlertBook
import io.github.cabinguard.core.alerts.AlertStatus
import io.github.cabinguard.core.alerts.AlertType
import io.github.cabinguard.core.alerts.Place
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.CabinClass
import io.github.cabinguard.core.cabin.CabinZone
import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.sensing.Activity
import io.github.cabinguard.core.sensing.ActivityInference
import io.github.cabinguard.core.sensing.Screen
import io.github.cabinguard.core.sensing.SeatSignals
import io.github.cabinguard.core.sensing.ThermalReason
import io.github.cabinguard.core.sensing.ThermalTrendRule
import io.github.cabinguard.core.sensing.TurbulenceConsensus
import io.github.cabinguard.core.sensing.TurbulenceLevel
import io.github.cabinguard.core.turbulence.PlanStep
import io.github.cabinguard.core.turbulence.Planner
import io.github.cabinguard.core.turbulence.CartState
import io.github.cabinguard.core.util.formatDecimals
import io.github.cabinguard.core.util.formatMinSec
import io.github.cabinguard.core.util.stableHash
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CabinTest {
    @Test
    fun a350HasThreeClassesAndThreeHundredTwelveSeats() {
        assertEquals(312, A350.seats.size)
        assertEquals(32, A350.seats.count { it.cabinClass == CabinClass.BUSINESS })
        assertEquals(24, A350.seats.count { it.cabinClass == CabinClass.PREMIUM })
        assertEquals(256, A350.seats.count { it.cabinClass == CabinClass.ECONOMY })
        assertEquals(8, A350.doors.size)
        assertEquals(8, A350.lavatories.size)
    }

    @Test
    fun everySeatBelongsToExactlyOneCrewZone() {
        for (s in A350.seats) {
            val owners = Crew.zones.values.filter { z -> z.seats.any { it.id == s.id } }
            assertEquals(1, owners.size, "seat ${s.id}")
        }
    }

    @Test
    fun everySeatHasABinAboveIt() {
        for (s in A350.seats) assertNotNull(A350.binFor(s.id), "bin for ${s.id}")
    }

    @Test
    fun crewAssignmentFollowsDoorAndAisleSide() {
        assertEquals("L1", Crew.forSeat(SeatId(2, 'A')).id)
        assertEquals("R4", Crew.forSeat(SeatId(58, 'K')).id)
        assertEquals("L3", Crew.forLavatory('E').id)
        assertEquals("R2", Crew.partner("L2"))
    }

    @Test
    fun seatIdParsing() {
        assertEquals(SeatId(45, 'A'), SeatId.parse(" 45a "))
        assertNull(SeatId.parse("0A"))
        assertNull(SeatId.parse("45Z"))
    }

    @Test
    fun formattingIsPlatformIndependent() {
        assertEquals("1:05", formatMinSec(65.2))
        assertEquals("0:00", formatMinSec(-3.0))
        assertEquals("41.5", 41.46.formatDecimals(1))
        assertEquals("-0.20", (-0.2).formatDecimals(2))
        assertEquals(stableHash("door L1"), stableHash("door L1"))
    }
}

class ThermalTrendRuleTest {
    private val seat = SeatId(33, 'G')

    @Test
    fun steadyWarmPhoneRaisesNothing() {
        val rule = ThermalTrendRule()
        var last = rule.record(seat, 0, 37.0)
        for (i in 1..12) last = rule.record(seat, i * 5_000L, 37.0 + if (i % 2 == 0) 0.3 else -0.3)
        assertNull(last.level)
    }

    @Test
    fun aFastRiseIsCaughtBeforeTheBatteryIsHot() {
        val rule = ThermalTrendRule()
        var last = rule.record(seat, 0, 38.0)
        for (i in 1..8) last = rule.record(seat, i * 5_000L, 38.0 + i * 0.4) // 4.8 °C per minute
        assertEquals(Severity.CAUTION, last.level)
        assertEquals(ThermalReason.RISING, last.reason)
        assertTrue(last.temperatureC!! < 45.0)
    }

    @Test
    fun aHotBatteryIsAWarning() {
        val rule = ThermalTrendRule()
        assertEquals(Severity.WARNING, rule.record(seat, 0, 56.0).level)
    }

    @Test
    fun oneSpikeIsNotATrend() {
        val rule = ThermalTrendRule()
        rule.record(seat, 0, 36.0)
        val r = rule.record(seat, 2_000, 41.0)
        assertNull(r.risePerMinute)
        assertNull(r.level)
    }
}

class TurbulenceConsensusTest {
    private val aft = A350.seats.filter { A350.zoneOf(it.x) == CabinZone.AFT }.map { it.id }

    @Test
    fun onePassengerWavingAPhoneIsNotTurbulence() {
        val c = TurbulenceConsensus()
        aft.take(20).forEachIndexed { i, s -> c.record(s, 1_000, if (i == 0) 0.9 else 0.01) }
        assertEquals(TurbulenceLevel.NONE, c.zone(CabinZone.AFT, 1_000).level)
    }

    @Test
    fun mostPhonesAgreeingIsTurbulence() {
        val c = TurbulenceConsensus()
        aft.take(20).forEachIndexed { i, s -> c.record(s, 1_000, if (i < 14) 0.3 else 0.02) }
        assertEquals(TurbulenceLevel.MODERATE, c.zone(CabinZone.AFT, 1_000).level)
        assertEquals(TurbulenceLevel.NONE, c.zone(CabinZone.FORWARD, 1_000).level)
    }

    @Test
    fun oldReadingsExpire() {
        val c = TurbulenceConsensus()
        aft.take(10).forEach { c.record(it, 1_000, 0.6) }
        assertEquals(TurbulenceLevel.SEVERE, c.zone(CabinZone.AFT, 1_500).level)
        assertEquals(TurbulenceLevel.NONE, c.zone(CabinZone.AFT, 20_000).level)
    }
}

class ActivityInferenceTest {
    @Test
    fun signalsMapToActivities() {
        assertEquals(Activity.AWAY, ActivityInference.infer(SeatSignals(occupied = false)))
        assertEquals(Activity.EATING, ActivityInference.infer(SeatSignals(occupied = true, trayDown = true, mealOnTray = true)))
        assertEquals(Activity.LAPTOP, ActivityInference.infer(SeatSignals(occupied = true, trayDown = true, socketWatts = 45.0)))
        assertEquals(Activity.SLEEPING, ActivityInference.infer(SeatSignals(occupied = true, stillMs = 9_000, recline = 0.8, screen = Screen.FILM)))
        assertEquals(Activity.WATCHING, ActivityInference.infer(SeatSignals(occupied = true, screen = Screen.SERIES)))
        assertEquals(Activity.READING, ActivityInference.infer(SeatSignals(occupied = true, readingLight = true)))
        assertEquals(Activity.RESTING, ActivityInference.infer(SeatSignals(occupied = true)))
    }
}

class AlertBookTest {
    @Test
    fun raisingTwiceUpdatesInsteadOfDuplicating() {
        val b = AlertBook()
        val p = Place(seat = SeatId(33, 'G'))
        b.raise(AlertType.DEVICE_OVERHEAT, Severity.CAUTION, p, 0, value = 41.0)
        b.raise(AlertType.DEVICE_OVERHEAT, Severity.CAUTION, p, 1_000, value = 42.0)
        assertEquals(1, b.active.size)
        assertEquals(42.0, b.active.single().value)
    }

    @Test
    fun escalationReopensAnAcknowledgedAlert() {
        val b = AlertBook()
        val p = Place(seat = SeatId(33, 'G'))
        val a = b.raise(AlertType.DEVICE_OVERHEAT, Severity.CAUTION, p, 0)
        b.acknowledge(a.id, 500)
        assertEquals(AlertStatus.ACKNOWLEDGED, b.active.single().status)
        b.raise(AlertType.DEVICE_OVERHEAT, Severity.WARNING, p, 1_000)
        assertEquals(AlertStatus.OPEN, b.active.single().status)
        assertEquals(Severity.WARNING, b.active.single().severity)
    }

    @Test
    fun criticalPhasesHoldOnlyNonSafetyCautions() {
        val b = AlertBook()
        val call = b.raise(AlertType.ASSISTANCE, Severity.CAUTION, Place(seat = SeatId(40, 'C')), 0)
        val smoke = b.raise(AlertType.SMOKE_REPORT, Severity.WARNING, Place(seat = SeatId(41, 'C')), 0)
        assertTrue(call.heldInCriticalPhase(critical = true))
        assertFalse(call.heldInCriticalPhase(critical = false))
        assertFalse(smoke.heldInCriticalPhase(critical = true))
    }

    @Test
    fun alertsGoToTheCrewAtThatDoorAndAisle() {
        assertEquals("R3", Place(seat = SeatId(40, 'H')).assignee)
        assertEquals("L4", Place(lavatory = 'G').assignee)
    }
}

class TurbulencePlannerTest {
    private fun plan(lead: Double, rows: Double) = Planner.plan(
        leadSeconds = lead,
        carts = listOf(CartState("Cart 1", inAisle = true, row = 36, rowsToGalley = rows)),
        hotDrinks = true, signOn = false, beltsOpen = 12, notSeated = 3, lavatoriesOccupied = 1, crewSeated = 0, crewTotal = 8,
    )

    @Test
    fun aCartReturnsWhenThereIsTime() {
        val p = plan(lead = 20.0, rows = 8.0)
        assertTrue(p.steps.any { it is PlanStep.ReturnCart })
        assertTrue(p.fits)
    }

    @Test
    fun aCartIsBrakedWhereItStandsWhenThereIsNot() {
        val p = plan(lead = 10.0, rows = 8.0)
        val park = p.steps.filterIsInstance<PlanStep.ParkCart>().single()
        assertEquals(36, park.row)
        assertFalse(p.secure)
    }
}
