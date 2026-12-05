package io.github.cabinguard.core

import io.github.cabinguard.core.belongings.BelongingsTracker
import io.github.cabinguard.core.belongings.CabinBag
import io.github.cabinguard.core.belongings.Channel
import io.github.cabinguard.core.belongings.LeftState
import io.github.cabinguard.core.belongings.PocketItem
import io.github.cabinguard.core.belongings.PocketKind
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.cabin.Equipment
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.evacuation.Assist
import io.github.cabinguard.core.evacuation.Evacuation
import io.github.cabinguard.core.evacuation.Occupant
import io.github.cabinguard.core.evacuation.Scenario
import io.github.cabinguard.core.evacuation.Strategy
import io.github.cabinguard.core.hygiene.CleaningPlanner
import io.github.cabinguard.core.hygiene.CleaningTask
import io.github.cabinguard.core.secure.CabinReadings
import io.github.cabinguard.core.secure.CabinSecure
import io.github.cabinguard.core.secure.SeatState
import io.github.cabinguard.core.secure.SecureItem
import io.github.cabinguard.core.secure.SecureKind
import io.github.cabinguard.core.secure.SecureRound
import io.github.cabinguard.core.util.stableHash
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** A full flight: about 86 % of seats taken, the same every run, with a few passengers who need help. */
private fun cabinOccupants(): List<Occupant> {
    val assists = listOf(Assist.WCHC, Assist.WCHS, Assist.BLND, Assist.DEAF, Assist.UMNR, Assist.INF)
    var k = 0
    return A350.seats.filter { stableHash("pax${it.id}") % 100 < 86 }.map {
        val a = if (stableHash("ssr${it.id}") % 40 == 0L && k < assists.size) assists[k++] else null
        Occupant(it.id.toString(), it.id, it.x, it.y, a)
    }
}

class EvacuationTest {
    private val people = cabinOccupants()

    @Test
    fun balancingBeatsEveryoneToTheNearestDoorWhenOneSideIsOnFire() {
        val plan = Evacuation.plan(people, Scenario.RIGHT_SIDE_FIRE)
        val nearest = plan.of(Strategy.NEAREST).seconds
        val ours = plan.ours.seconds
        assertTrue(plan.results.all { it.everyoneOut })
        assertTrue(ours < nearest, "ours $ours vs nearest $nearest")
        assertTrue(plan.ours.rerouted > 0)
        // nobody uses a blocked door
        assertTrue(plan.ours.perDoor.filter { it.door.startsWith("R") }.all { it.people == 0 })
    }

    @Test
    fun liveReroutingSavesTimeWhenASlideFails() {
        val plan = Evacuation.plan(people, Scenario.RIGHT_FIRE_L2_SLIDE_FAILS)
        val fixed = plan.of(Strategy.BALANCED).seconds
        val live = plan.ours.seconds
        assertTrue(live < fixed, "live $live vs fixed $fixed")
        assertTrue(plan.ours.liveMoves > 0)
    }

    @Test
    fun withAllDoorsTheCabinIsEmptyWellWithinNinetySeconds() {
        val plan = Evacuation.plan(people, Scenario.ALL_DOORS)
        assertTrue(plan.ours.seconds <= Evacuation.CERTIFICATION_TARGET_S, "took ${plan.ours.seconds}")
        assertEquals(people.size, plan.ours.perDoor.sumOf { it.people })
    }

    @Test
    fun theModelIsDeterministic() {
        val a = Evacuation.plan(people, Scenario.L2_R3_BLOCKED).ours.seconds
        val b = Evacuation.plan(people, Scenario.L2_R3_BLOCKED).ours.seconds
        assertEquals(a, b)
    }
}

class CabinSecureTest {
    private val everyoneBelted = A350.seats.associate { it.id to SeatState(passenger = true, occupied = true, buckled = true) }
    private val allChecked = Crew.members.associate { it.id to Crew.equipment(it.id).toSet() }

    private fun readings(seats: Map<SeatId, SeatState> = everyoneBelted, bins: Set<String> = emptySet(), lavs: Set<Char> = emptySet()) =
        CabinReadings(seats, bins, lavs, emptyList(), allChecked)

    @Test
    fun theChecklistNamesTheSeatsThatAreNotReady() {
        val seats = everyoneBelted + (SeatId(45, 'A') to SeatState(true, occupied = true, buckled = false)) +
            (SeatId(46, 'B') to SeatState(true, occupied = true, buckled = true, reclined = true))
        val lines = CabinSecure.checklist("L3", readings(seats), SecureKind.BEFORE_LANDING)
        assertEquals(listOf("45A"), lines.first { it.item == SecureItem.BELTS }.open)
        assertEquals(listOf("46B"), lines.first { it.item == SecureItem.UPRIGHT }.open)
        assertTrue(CabinSecure.checklist("R3", readings(seats), SecureKind.BEFORE_LANDING).all { it.ok })
    }

    @Test
    fun aZoneCanOnlyBeReportedWhenEveryLineIsGreenAndThePurserOnlyAfterAllEight() {
        val round = SecureRound(SecureKind.BEFORE_LANDING, 0)
        val busy = CabinSecure.checklist("L4", readings(lavs = setOf('G')), SecureKind.BEFORE_LANDING)
        assertFalse(round.reportZone("L4", busy, 100))
        assertFalse(round.reportCabin(100))
        for (c in Crew.members) assertTrue(round.reportZone(c.id, CabinSecure.checklist(c.id, readings(), SecureKind.BEFORE_LANDING), 200))
        assertTrue(round.reportCabin(300))
        assertEquals(300L, round.cabinReadyAtMs)
    }

    @Test
    fun beforeTakeOffTheSafetyEquipmentIsPartOfTheCheck() {
        val missing = CabinReadings(everyoneBelted, emptySet(), emptySet(), emptyList(), allChecked + ("L1" to setOf(Equipment.FLASHLIGHT)))
        val line = CabinSecure.checklist("L1", missing, SecureKind.BEFORE_TAKEOFF).first { it.item == SecureItem.EQUIPMENT }
        assertTrue(Equipment.DEFIBRILLATOR.name in line.open)
    }
}

class BelongingsTest {
    private val owner = SeatId(49, 'A')

    @Test
    fun anItemLeftBehindIsTracedToItsOwnerAndTheOwnerIsContacted() {
        val t = BelongingsTracker(listOf(PocketItem(owner, PocketKind.PASSPORT)), emptyList())
        t.ownerLeft(owner, "L2", 0)
        val item = t.left.single()
        assertEquals("L2", item.exitDoor)
        t.step(0) { _, _ -> false }
        t.step(BelongingsTracker.SMS_AFTER_MS) { _, _ -> false }
        t.step(BelongingsTracker.CALL_AFTER_MS) { _, ch -> ch == Channel.CALL }
        val after = t.left.single()
        assertEquals(listOf(Channel.APP, Channel.SMS, Channel.CALL), after.contacts.map { it.channel })
        assertEquals(LeftState.COMING_BACK, after.state)
        t.handOver(after.id)
        assertEquals(LeftState.RETURNED, t.left.single().state)
    }

    @Test
    fun aBagInSomebodyElsesBinIsStillFoundByItsTag() {
        val bin = A350.bins.first { it.id != A350.binFor(owner)!!.id && it.position == 'L' }
        val t = BelongingsTracker(emptyList(), listOf(CabinBag("CG123456", owner, bin.id), CabinBag(null, SeatId(50, 'A'), bin.id)))
        t.ownerLeft(owner, "L2", 0)
        assertTrue(t.left.single().wrongBin)
        t.cabinEmpty(1_000)
        val untagged = t.left.first { it.owner == null }
        assertEquals(LeftState.LOST_AND_FOUND, untagged.state)
        assertNotNull(untagged.reference)
    }

    @Test
    fun nobodyAnsweringEndsInLostAndFound() {
        val t = BelongingsTracker(listOf(PocketItem(owner, PocketKind.HEADPHONES)), emptyList())
        t.ownerLeft(owner, "L1", 0)
        for (s in 0..30) t.step(s * 1_000L) { _, _ -> false }
        assertEquals(LeftState.LOST_AND_FOUND, t.left.single().state)
    }

    @Test
    fun takenItemsAreNotReported() {
        val t = BelongingsTracker(listOf(PocketItem(owner, PocketKind.BOOK)), emptyList())
        t.take("P-$owner")
        t.ownerLeft(owner, "L1", 0)
        assertTrue(t.left.isEmpty())
    }
}

class CleaningPlanTest {
    @Test
    fun theContactZoneComesFirstAndStaysInsideTheCabin() {
        val plan = CleaningPlanner.plan(listOf(SeatId(52, 'A')), setOf(SeatId(10, 'A')), mapOf('G' to 9, 'H' to 3), keptLavatory = 'H')
        val first = plan.first()
        assertEquals(CleaningTask.CONTACT_ZONE, first.task)
        assertTrue("50A" in first.units && "54K" in first.units)
        assertFalse(first.units.any { it.startsWith("42") || it.startsWith("55") })
        assertEquals("Lav H", plan.first { it.task == CleaningTask.LAVATORIES }.units.first())
    }
}
