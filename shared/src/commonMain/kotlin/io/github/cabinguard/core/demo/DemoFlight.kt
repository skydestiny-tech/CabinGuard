package io.github.cabinguard.core.demo

import io.github.cabinguard.core.alerts.Alert
import io.github.cabinguard.core.alerts.AlertBook
import io.github.cabinguard.core.alerts.AlertType
import io.github.cabinguard.core.alerts.Place
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.belongings.BelongingsTracker
import io.github.cabinguard.core.belongings.CabinBag
import io.github.cabinguard.core.belongings.LeftState
import io.github.cabinguard.core.belongings.PocketItem
import io.github.cabinguard.core.belongings.PocketKind
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.CabinClass
import io.github.cabinguard.core.cabin.CabinZone
import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.cabin.CrewRole
import io.github.cabinguard.core.cabin.Equipment
import io.github.cabinguard.core.cabin.Seat
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.cabin.Side
import io.github.cabinguard.core.evacuation.Assist
import io.github.cabinguard.core.evacuation.EvacPlan
import io.github.cabinguard.core.evacuation.Evacuation
import io.github.cabinguard.core.evacuation.EvacuationRun
import io.github.cabinguard.core.evacuation.Occupant
import io.github.cabinguard.core.evacuation.Scenario
import io.github.cabinguard.core.evacuation.Strategy
import io.github.cabinguard.core.hygiene.CleaningPlanner
import io.github.cabinguard.core.secure.CabinReadings
import io.github.cabinguard.core.secure.CabinSecure
import io.github.cabinguard.core.secure.CartPosition
import io.github.cabinguard.core.secure.SeatState
import io.github.cabinguard.core.secure.SecureKind
import io.github.cabinguard.core.secure.SecureRound
import io.github.cabinguard.core.sensing.Activity
import io.github.cabinguard.core.sensing.ActivityInference
import io.github.cabinguard.core.sensing.Screen
import io.github.cabinguard.core.sensing.SeatSignals
import io.github.cabinguard.core.sensing.ThermalTrendRule
import io.github.cabinguard.core.sensing.TurbulenceConsensus
import io.github.cabinguard.core.sensing.TurbulenceLevel
import io.github.cabinguard.core.turbulence.CartState
import io.github.cabinguard.core.turbulence.Planner
import io.github.cabinguard.core.turbulence.TurbulencePlan
import io.github.cabinguard.core.util.formatDecimals
import io.github.cabinguard.core.util.formatMinSec
import io.github.cabinguard.core.util.stableHash
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.min
import kotlin.random.Random

private enum class Behaviour { WATCH, SLEEP, READ, WORK, PHONE, REST }

private class Pax(val seat: Seat, val assist: Assist?, val volunteer: Boolean) {
    var occupied = true
    var buckled = true
    var buckleAtMs: Long? = null
    var returnAtMs: Long? = null
    var straggler = false
    var sharing = true
    var baseTemp = 33.0
    var tempC = 33.0
    var heating = false
    var behaviour = Behaviour.REST
    var behaviourUntil = 0L
    var stillSinceMs = 0L
    var lax = false
    var reclined = false
    var trayDown = false
    var eating = false
    var dnd = false
    var help: HelpKind? = null
    var unwell = false
    var gone = false
    var exitAtMs: Long? = null
    var forgetPocket = false
    var forgetBag = false
    val id: SeatId get() = seat.id
}

private class Cart(val id: String, val side: Side, val rows: List<Int>, val galleyX: Double) {
    var pos = 0.0 // index into rows
    var inAisle = true
    var braked = false
    var returning = false
    val row: Int get() = rows[min(rows.size - 1, max(0, pos.toInt()))]
    val x: Double get() = if (inAisle) A350.rowX.getValue(row) else galleyX
    val y: Double get() = side.sign * A350.aisleY(x)
    val rowsToGalley: Double get() = abs(A350.rowX.getValue(row) - galleyX) / 0.79
}

private class Lav(val id: Char) {
    var occupant: Pax? = null
    var until = 0L
    var locked = true
    var still = false
    var stillSince = 0L
    var visits = 0
}

/**
 * The scripted demo flight: a night cruise, a phone overheating, turbulence, an unresponsive lavatory occupant, a
 * medical call, landing, deplaning with belongings left behind, boarding and a rejected take-off with an evacuation.
 *
 * Everything the screens show is computed by the shared safety rules from simulated sensor readings. The simulation
 * is deterministic for a given seed, so the same story plays on every platform and in the tests.
 */
class DemoFlight(private val seed: Int = 7) {
    private var rnd = Random(seed)
    var nowMs: Long = 0
        private set
    private var stepAccumMs = 0L

    private var phase = FlightPhase.CRUISE
    private var altitudeFt = 39_000.0
    private val instruments = io.github.cabinguard.core.flight.FlightModel()
    private var manualSign = false
    private var caption = Caption(CaptionKey.NIGHT_CRUISE)

    private lateinit var pax: Map<SeatId, Pax>
    private lateinit var carts: List<Cart>
    private lateinit var lavs: Map<Char, Lav>
    private val crewSeatedAt = mutableMapOf<String, Long>()
    private val crewSitting = mutableSetOf<String>()

    private var alerts = AlertBook()
    private var thermal = ThermalTrendRule()
    private var turb = TurbulenceConsensus()
    private val messages = ArrayDeque<CrewMessage>()

    private var hotSeat: SeatId? = null
    private var stillLav: Char? = null
    private var medicalSeat: SeatId? = null
    private val unwellSeats = mutableListOf<SeatId>()
    private var keptLav: Char? = null

    private var forecastLevel: TurbulenceLevel? = null
    private var onsetMs = 0L
    private var turbEndMs = 0L
    private var securedAtMs: Long? = null
    private var plan: TurbulencePlan? = null
    private val parkedCarts = mutableSetOf<String>()
    private val turbReports = mutableListOf<TurbulenceReport>()
    private val peakG = mutableMapOf<CabinZone, Double>()

    private var secure: SecureRound? = null
    private var secureAck = false
    private val pastRounds = mutableListOf<SecureView>()
    private val equipment = mutableMapOf<String, MutableSet<Equipment>>()
    private var equipmentFrom = 0L

    private var tracker = BelongingsTracker(emptyList(), emptyList())
    private val doorsArmed = A350.doors.associate { it.id to true }.toMutableMap()

    private var evacRun: EvacuationRun? = null
    private var evacPlan: EvacPlan? = null
    private var evacLastStep = 0L
    private var evacDoneMs: Long? = null
    private val incidents = mutableListOf<IncidentReport>()
    private val reportedAlertIds = mutableSetOf<Int>()

    private val fired = mutableSetOf<Int>()
    private var wasSign = false
    private var lastSignOnMs: Long? = null
    private val greenSince = mutableMapOf<String, Long>()

    init {
        reset()
    }

    // ------------------------------------------------------------------ setup

    private fun reset() {
        rnd = Random(seed)
        nowMs = 0
        stepAccumMs = 0
        phase = FlightPhase.CRUISE
        altitudeFt = 39_000.0
        instruments.reset()
        manualSign = false
        caption = Caption(CaptionKey.NIGHT_CRUISE, listOf("0"))
        val assists = listOf(Assist.WCHC, Assist.WCHS, Assist.BLND, Assist.DEAF, Assist.UMNR, Assist.INF)
        var k = 0
        pax = A350.seats.filter { stableHash("pax${it.id}") % 100 < 86 }.associate { s ->
            val a = if (stableHash("ssr${s.id}") % 40 == 0L && k < assists.size) assists[k++] else null
            val p = Pax(s, a, volunteer = stableHash("doc${s.id}") % 60 == 7L)
            p.sharing = stableHash("share${s.id}") % 100 < 85
            p.baseTemp = 31.0 + (stableHash("t${s.id}") % 50) / 10.0
            p.tempC = p.baseTemp
            p.behaviour = pickBehaviour(s)
            p.behaviourUntil = (rnd.nextDouble() * 30_000).toLong()
            p.lax = stableHash("lax${s.id}") % 100 < 4
            p.dnd = p.behaviour == Behaviour.SLEEP && rnd.nextDouble() < 0.4
            p.buckled = rnd.nextDouble() < 0.9
            p.forgetPocket = stableHash("pk${s.id}") % 100 < 3
            p.forgetBag = stableHash("bg${s.id}") % 100 < 2
            s.id to p
        }
        carts = listOf(
            Cart("Cart 1", Side.LEFT, A350.rows.filter { it in 31..42 }, 17.6),
            Cart("Cart 2", Side.RIGHT, A350.rows.filter { it in 43..59 }.reversed(), 49.3),
        )
        carts[0].pos = 3.0
        carts[1].pos = 5.0
        lavs = A350.lavatories.associate { it.id to Lav(it.id) }
        crewSeatedAt.clear(); crewSitting.clear()
        alerts = AlertBook(); thermal = ThermalTrendRule(); turb = TurbulenceConsensus()
        messages.clear()
        hotSeat = null; stillLav = null; medicalSeat = null; unwellSeats.clear(); keptLav = null
        forecastLevel = null; securedAtMs = null; plan = null; parkedCarts.clear(); turbReports.clear(); peakG.clear()
        secure = null; secureAck = false; pastRounds.clear()
        equipment.clear(); Crew.members.forEach { equipment[it.id] = Crew.equipment(it.id).toMutableSet() }
        val pockets = pax.values.filter { stableHash("pocket${it.id}") % 100 < 23 || it.forgetPocket }
            .map { PocketItem(it.id, PocketKind.entries[(stableHash("kind${it.id}") % PocketKind.entries.size).toInt()]) }
        val bags = pax.values.filter { stableHash("bag${it.id}") % 100 < 70 || it.forgetBag }.mapNotNull { p ->
            val own = A350.binFor(p.id) ?: return@mapNotNull null
            val elsewhere = stableHash("move${p.id}") % 100 < 18
            val bin = if (elsewhere) A350.bins.filter { it.position == own.position && abs(it.x0 - own.x0) in 1.0..4.0 }.firstOrNull() ?: own else own
            val tag = if (stableHash("tag${p.id}") % 100 < 96) "CG${100000 + stableHash("tagno${p.id}") % 900000}" else null
            CabinBag(tag, p.id, bin.id)
        }
        tracker = BelongingsTracker(pockets, bags)
        A350.doors.forEach { doorsArmed[it.id] = true }
        evacRun = null; evacPlan = null; evacDoneMs = null
        incidents.clear(); reportedAlertIds.clear()
        fired.clear()
        wasSign = false; lastSignOnMs = null; greenSince.clear()
        caption = Caption(CaptionKey.NIGHT_CRUISE, listOf(pax.values.count { it.sharing }.toString()))
    }

    private fun pickBehaviour(s: Seat): Behaviour {
        val r = rnd.nextDouble()
        val sleepBias = if (s.cabinClass == CabinClass.BUSINESS) 0.2 else 0.0
        return when {
            r < 0.36 -> Behaviour.WATCH
            r < 0.56 + sleepBias -> Behaviour.SLEEP
            r < 0.66 + sleepBias -> Behaviour.READ
            r < 0.73 + sleepBias -> Behaviour.WORK
            r < 0.82 + sleepBias -> Behaviour.PHONE
            else -> Behaviour.REST
        }
    }

    // ------------------------------------------------------------------ public controls

    val chapter: Chapter get() = Chapter.entries.last { nowMs / 1000.0 >= it.startS }

    /** Advances the demo by [dtMs] milliseconds of demo time. */
    fun advance(dtMs: Long) {
        stepAccumMs += dtMs
        while (stepAccumMs >= STEP_MS) {
            stepAccumMs -= STEP_MS
            step()
        }
    }

    /** Restarts and fast-forwards to the start of [chapter]. */
    fun jumpTo(chapter: Chapter) {
        reset()
        val target = (chapter.startS * 1000).toLong()
        while (nowMs < target) step()
    }

    fun acknowledge(alertId: Int) {
        val a = alerts.all.firstOrNull { it.id == alertId } ?: return
        alerts.acknowledge(alertId, nowMs)
        if (a.type == AlertType.BELTS_OPEN) promptBuckle()
        if (a.type == AlertType.ILLNESS) unwellSeats.lastOrNull()?.let { keptLav = keptLav ?: 'H' }
    }

    fun resolve(alertId: Int) {
        val a = alerts.resolve(alertId, nowMs) ?: return
        when (a.type) {
            AlertType.DEVICE_OVERHEAT -> a.place.seat?.let { coolDown(it) }
            AlertType.LAV_NO_MOVEMENT -> a.place.lavatory?.let { lavs[it]?.still = false }
            AlertType.MEDICAL, AlertType.ASSISTANCE, AlertType.SMOKE_REPORT -> a.place.seat?.let { pax[it]?.help = null }
            AlertType.BELTS_OPEN -> promptBuckle()
            AlertType.DOOR_ARMED_AT_GATE -> a.place.door?.let { doorsArmed[it] = false }
            else -> Unit
        }
    }

    /** A crew member taps "zone secure" on their phone. Refused while a checklist line is open. */
    fun reportZone(crewId: String): Boolean {
        val r = secure ?: return false
        val ok = r.reportZone(crewId, CabinSecure.checklist(crewId, readings(), r.kind), nowMs)
        if (ok && crewId != Crew.PURSER) say(crewId, Crew.PURSER, MessageKind.ZONE_SECURE, listOf(crewId))
        return ok
    }

    /** The purser reports the cabin to the flight deck. */
    fun reportCabin(): Boolean {
        val r = secure ?: return false
        if (!r.reportCabin(nowMs)) return false
        say(Crew.PURSER, "FD", MessageKind.CABIN_SECURE, listOf(if (r.kind == SecureKind.BEFORE_LANDING) "landing" else "takeoff"))
        return true
    }

    fun checkEquipment(crewId: String, item: Equipment) {
        equipment.getOrPut(crewId) { mutableSetOf() } += item
    }

    /** The passenger app's help buttons. */
    fun requestHelp(seat: SeatId, kind: HelpKind) {
        val p = pax[seat] ?: return
        p.help = kind
        val type = when (kind) {
            HelpKind.MEDICAL -> AlertType.MEDICAL
            HelpKind.SMOKE -> AlertType.SMOKE_REPORT
            HelpKind.OTHER -> AlertType.ASSISTANCE
        }
        val sev = if (kind == HelpKind.OTHER) Severity.CAUTION else Severity.WARNING
        val volunteer = if (kind == HelpKind.MEDICAL) nearestVolunteer(seat) else null
        alerts.raise(type, sev, Place(seat = seat), nowMs, items = listOfNotNull(volunteer?.toString()))
    }

    fun setSharing(seat: SeatId, on: Boolean) {
        val p = pax[seat] ?: return
        p.sharing = on
        if (!on) {
            thermal.forget(seat)
            turb.forget(seat)
        }
    }

    fun handOver(itemId: String) = tracker.handOver(itemId)

    /** What-if comparison for the evacuation screen. */
    fun planEvacuation(scenario: Scenario): EvacPlan = Evacuation.plan(occupants(), scenario)

    // ------------------------------------------------------------------ the step

    private fun step() {
        nowMs += STEP_MS
        script()
        flight()
        passengers()
        lavatories()
        cartsStep()
        crewStep()
        sensing()
        secureStep()
        belongingsStep()
        evacuationStep()
        incidentsStep()
    }

    private fun at(s: Double, action: () -> Unit) {
        val key = (s * 10).toInt()
        if (nowMs >= (s * 1000).toLong() && fired.add(key)) action()
    }

    private fun cap(key: CaptionKey, vararg args: String) {
        caption = Caption(key, args.toList())
    }

    private fun say(from: String, to: String, kind: MessageKind, args: List<String> = emptyList()) {
        messages.addFirst(CrewMessage(nowMs, from, to, kind, args))
        while (messages.size > 80) messages.removeLast()
    }

    private fun script() {
        // phone overheating
        at(3.0) {
            val seat = pax.values.filter { it.sharing && it.seat.cabinClass == CabinClass.ECONOMY && it.assist == null && it.occupied }
                .minBy { stableHash("hot${it.id}") }
            seat.heating = true
            seat.tempC = 35.0
            hotSeat = seat.id
            cap(CaptionKey.OVERHEAT_START, seat.id.toString())
        }
        at(24.0) {
            alerts.active.firstOrNull { it.type == AlertType.DEVICE_OVERHEAT }?.let { acknowledge(it.id); cap(CaptionKey.OVERHEAT_CAUTION, it.place.toString()) }
        }
        at(34.5) { if (alerts.active.any { it.type == AlertType.DEVICE_OVERHEAT && it.severity == Severity.WARNING }) cap(CaptionKey.OVERHEAT_WARNING) }
        at(42.0) {
            alerts.active.filter { it.type == AlertType.DEVICE_OVERHEAT }.forEach { resolve(it.id) }
            cap(CaptionKey.OVERHEAT_SECURED)
        }
        // turbulence
        at(48.0) {
            forecastLevel = TurbulenceLevel.MODERATE
            onsetMs = nowMs + 20_000
            turbEndMs = onsetMs + 18_000
            securedAtMs = null
            peakG.clear()
            say("FD", "ALL", MessageKind.FD_TURBULENCE, listOf("MODERATE", "0:20"))
            val p = currentPlan()
            for (c in carts.filter { it.inAisle }) {
                if (p.steps.any { it is io.github.cabinguard.core.turbulence.PlanStep.ReturnCart && it.cart == c.id }) c.returning = true
                else { c.braked = true; parkedCarts += c.id }
            }
            cap(CaptionKey.TURB_FORECAST, formatMinSec(20.0))
        }
        at(50.0) { manualSign = true }
        at(66.0) { securedAtMs?.let { cap(CaptionKey.TURB_SECURE, formatMinSec((onsetMs - it) / 1000.0)) } }
        at(70.0) { cap(CaptionKey.TURB_ONSET) }
        at(88.0) {
            val r = TurbulenceReport(TurbulenceLevel.MODERATE, (turbEndMs - onsetMs) / 1000.0, securedAtMs?.let { (onsetMs - it) / 1000.0 }, peakG.toMap(),
                cartsSecured = carts.count { !it.inAisle || it.braked }, carts = carts.size, crewSeated = crewSitting.size)
            turbReports += r
            cap(CaptionKey.TURB_REPORT, (r.durationS).formatDecimals(0), (peakG.values.maxOrNull() ?: 0.0).formatDecimals(2))
        }
        at(92.0) {
            manualSign = false
            forecastLevel = null
            plan = null
            carts.forEach { it.braked = false; it.returning = false; if (!it.inAisle) { it.inAisle = true } }
            parkedCarts.clear()
            alerts.resolveWhere(nowMs) { it.type == AlertType.TURBULENCE || it.type == AlertType.BELTS_OPEN || it.type == AlertType.LAV_OCCUPIED_BELTS_ON }
        }
        // lavatory: someone stops moving
        at(96.0) {
            val l = lavs.getValue('E')
            l.occupant?.let { it.occupied = true }
            val p = pax.values.filter { it.occupied && A350.zoneOf(it.seat.x) == CabinZone.MID && it.assist == null }.minBy { stableHash("lav${it.id}") }
            p.occupied = false
            l.occupant = p; l.until = Long.MAX_VALUE; l.locked = false; l.visits++
            stillLav = 'E'
            cap(CaptionKey.LAV_UNLOCKED, "E")
        }
        at(98.0) { lavs.getValue('E').also { it.still = true; it.stillSince = nowMs }; cap(CaptionKey.LAV_STILL, "E") }
        at(112.0) { alerts.active.firstOrNull { it.type == AlertType.LAV_NO_MOVEMENT }?.let { acknowledge(it.id) } }
        at(116.0) {
            alerts.active.filter { it.type == AlertType.LAV_NO_MOVEMENT }.forEach { resolve(it.id) }
            lavs.getValue('E').until = nowMs + 1500
            cap(CaptionKey.LAV_OK, "E")
        }
        // medical call, then a passenger who feels unwell
        at(121.0) {
            val p = pax.values.filter { it.occupied && it.seat.cabinClass == CabinClass.ECONOMY && it.assist == null && !it.volunteer }.minBy { stableHash("med${it.id}") }
            medicalSeat = p.id
            requestHelp(p.id, HelpKind.MEDICAL)
            val v = nearestVolunteer(p.id)
            cap(CaptionKey.MEDICAL_CALL, p.id.toString(), v?.toString() ?: "-")
        }
        at(126.0) { alerts.active.firstOrNull { it.type == AlertType.MEDICAL }?.let { acknowledge(it.id) } }
        at(131.0) {
            val p = pax.values.filter { it.occupied && it.seat.row in 50..53 && it.assist == null }.minBy { stableHash("ill${it.id}") }
            p.unwell = true
            unwellSeats += p.id
            alerts.raise(AlertType.ILLNESS, Severity.CAUTION, Place(seat = p.id), nowMs, items = CleaningPlanner.contactSeats(listOf(p.id)).map { it.toString() })
            cap(CaptionKey.ILLNESS, p.id.toString(), CleaningPlanner.contactSeats(listOf(p.id)).size.toString())
        }
        at(135.0) { alerts.active.firstOrNull { it.type == AlertType.ILLNESS }?.let { acknowledge(it.id) } }
        at(140.0) { alerts.active.filter { it.type == AlertType.MEDICAL || it.type == AlertType.ILLNESS }.forEach { resolve(it.id) } }
        // descent and landing
        at(146.0) {
            phase = FlightPhase.DESCENT
            say("FD", "ALL", MessageKind.FD_DESCENT)
            openRound(SecureKind.BEFORE_LANDING)
            cap(CaptionKey.DESCENT)
        }
        at(152.0) {
            phase = FlightPhase.APPROACH
            val strag = pax.values.filter { it.occupied && it.assist == null }.sortedBy { stableHash("strag${it.id}") }.take(3)
            strag.forEach { it.straggler = true; it.buckled = false; it.buckleAtMs = null }
        }
        at(161.0) { alerts.active.firstOrNull { it.type == AlertType.BELTS_OPEN }?.let { cap(CaptionKey.BELTS_CHECK, it.items.size.toString()) } }
        at(165.0) { alerts.active.filter { it.type == AlertType.BELTS_OPEN }.forEach { acknowledge(it.id) }; promptBuckle() }
        at(172.0) { secure?.cabinReadyAtMs?.let { cap(CaptionKey.CABIN_SECURE_LANDING, formatMinSec((it - secure!!.startedAtMs) / 1000.0)) } }
        at(178.0) { phase = FlightPhase.LANDING; cap(CaptionKey.TOUCHDOWN) }
        at(186.0) { phase = FlightPhase.TAXI_IN }
        at(193.0) {
            phase = FlightPhase.PARKED
            say(Crew.PURSER, "ALL", MessageKind.PURSER_DISARM)
            A350.doors.forEach { doorsArmed[it.id] = it.id == "L2" }
        }
        at(195.0) {
            alerts.raise(AlertType.DOOR_ARMED_AT_GATE, Severity.WARNING, Place(door = "L2"), nowMs)
            cap(CaptionKey.DOOR_ARMED, "L2")
        }
        at(197.0) { alerts.active.filter { it.type == AlertType.DOOR_ARMED_AT_GATE }.forEach { resolve(it.id) } }
        // deplaning
        at(199.0) { cap(CaptionKey.DEPLANING, tracker.remindersFor(pax.keys).size.toString()) }
        at(200.0) { startDeplaning() }
        at(214.0) { tracker.left.firstOrNull { it.owner != null }?.let { cap(CaptionKey.ITEM_LEFT, it.owner.toString(), it.exitDoor ?: "-") } }
        at(236.0) {
            tracker.cabinEmpty(nowMs)
            val plan = CleaningPlanner.plan(unwellSeats, pax.keys, lavs.mapValues { it.value.visits }, keptLav)
            cap(CaptionKey.CLEANING, plan.sumOf { it.minutes(6) }.toString())
        }
        at(242.0) {
            val l = tracker.left
            cap(CaptionKey.BELONGINGS_SUMMARY, l.size.toString(), l.count { it.state == LeftState.RETURNED || it.state == LeftState.COMING_BACK }.toString(), l.count { it.state == LeftState.LOST_AND_FOUND }.toString())
        }
        // next flight: boarding, take-off, rejected take-off, evacuation
        at(246.0) { reboard(); cap(CaptionKey.BOARDING) }
        at(252.0) { A350.doors.forEach { doorsArmed[it.id] = true }; say(Crew.PURSER, "ALL", MessageKind.PURSER_ARM) }
        at(253.0) { secure?.cabinReadyAtMs?.let { cap(CaptionKey.CABIN_SECURE_TAKEOFF, formatMinSec((it - secure!!.startedAtMs) / 1000.0)) } }
        at(256.0) { phase = FlightPhase.TAKEOFF_ROLL; say("FD", "ALL", MessageKind.FD_TAKEOFF_SEATS); cap(CaptionKey.TAKEOFF) }
        at(260.0) { phase = FlightPhase.REJECTED_TAKEOFF; say("FD", "ALL", MessageKind.FD_AT_STATIONS); cap(CaptionKey.REJECTED) }
        at(263.0) { phase = FlightPhase.STOPPED }
        at(264.0) {
            val p = planEvacuation(Scenario.RIGHT_SIDE_FIRE)
            evacPlan = p
            cap(CaptionKey.EVAC_PLAN, formatMinSec(p.ours.seconds), formatMinSec(p.of(Strategy.NEAREST).seconds))
        }
        at(268.0) { startEvacuation(Scenario.RIGHT_SIDE_FIRE) }
    }

    // ------------------------------------------------------------------ flight

    private fun flight() {
        val t = nowMs / 1000.0
        altitudeFt = when (phase) {
            FlightPhase.CRUISE -> 39_000.0
            FlightPhase.DESCENT -> max(11_000.0, 39_000 - (t - 146) * 4_700)
            FlightPhase.APPROACH -> max(0.0, 11_000 - (t - 152) * 420)
            else -> 0.0
        }
        val rough = forecastLevel != null && nowMs in onsetMs..turbEndMs
        instruments.step(t, STEP_MS / 1000.0, phase, altitudeFt, if (rough) 2 else 0)
        val sign = phase.beltSign || manualSign || evacRun != null
        if (sign && !wasSign) onSignOn()
        if (!sign && wasSign) onSignOff()
        wasSign = sign
    }

    private val beltSign: Boolean get() = phase.beltSign || manualSign || evacRun != null

    private val uprightRequired: Boolean get() = phase.critical || secure?.kind == SecureKind.BEFORE_TAKEOFF

    private fun onSignOn() {
        for (p in pax.values) {
            if (p.gone) continue
            if (!p.occupied && lavs.values.none { it.occupant === p }) p.returnAtMs = nowMs + 2_000 + (rnd.nextDouble() * 9_000).toLong()
            if (p.occupied && !p.buckled && !p.straggler) p.buckleAtMs = nowMs + 1_500 + (rnd.nextDouble() * 7_500).toLong()
        }
        for (l in lavs.values) if (l.occupant != null && !l.still && l.until > nowMs + 9_000) l.until = nowMs + 3_000 + (rnd.nextDouble() * 6_000).toLong()
        crewSitting.clear()
        for (c in Crew.members) crewSeatedAt[c.id] = nowMs + (2_000 + stableHash("sit${c.id}") % 4_000).toLong()
    }

    private fun onSignOff() {
        crewSitting.clear()
        crewSeatedAt.clear()
    }

    private fun promptBuckle() {
        for (p in pax.values) if (p.straggler) { p.straggler = false; p.buckleAtMs = nowMs + 1_000 + (rnd.nextDouble() * 2_000).toLong() }
    }

    // ------------------------------------------------------------------ passengers and cabin

    private fun passengers() {
        val upright = uprightRequired
        for (p in pax.values) {
            if (p.gone) continue
            p.exitAtMs?.let { if (nowMs >= it) leave(p) }
            if (p.gone) continue
            p.returnAtMs?.let { if (nowMs >= it) { p.occupied = true; p.returnAtMs = null; if (beltSign && !p.straggler) p.buckleAtMs = nowMs + 1_000 + (rnd.nextDouble() * 3_000).toLong() } }
            p.buckleAtMs?.let { if (nowMs >= it && p.occupied) { p.buckled = true; p.buckleAtMs = null } }
            if (!beltSign && p.occupied && p.buckled && rnd.nextDouble() < 0.0004) p.buckled = false
            if (!beltSign && p.occupied && !p.buckled && rnd.nextDouble() < 0.0008) p.buckled = true
            if (nowMs >= p.behaviourUntil && !upright) {
                p.behaviour = pickBehaviour(p.seat)
                p.behaviourUntil = nowMs + 20_000 + (rnd.nextDouble() * 40_000).toLong()
                if (p.behaviour == Behaviour.SLEEP) p.stillSinceMs = nowMs
            }
            if (upright) {
                val late = p.lax && phase == FlightPhase.APPROACH && nowMs - 152_000 < 10_000
                p.reclined = late
                p.trayDown = false
                p.eating = false
            } else {
                p.reclined = p.behaviour == Behaviour.SLEEP || (p.behaviour == Behaviour.WATCH && stableHash("rec${p.id}") % 3 == 0L)
                p.trayDown = p.behaviour == Behaviour.WORK || p.eating
            }
        }
    }

    private fun signals(p: Pax): SeatSignals = SeatSignals(
        occupied = p.occupied && !p.gone,
        trayDown = p.trayDown,
        mealOnTray = p.eating,
        socketWatts = if (p.behaviour == Behaviour.WORK) 45.0 else 0.0,
        stillMs = if (p.behaviour == Behaviour.SLEEP) nowMs - p.stillSinceMs + ActivityInference.STILL_MS else 0,
        readingLight = p.behaviour == Behaviour.READ,
        screen = when {
            p.behaviour == Behaviour.WATCH -> if (stableHash("scr${p.id}") % 2 == 0L) Screen.FILM else Screen.SERIES
            p.behaviour == Behaviour.SLEEP -> Screen.OFF
            else -> Screen.MAP
        },
        recline = if (p.reclined) 0.8 else 0.0,
        phoneActive = p.behaviour == Behaviour.PHONE,
    )

    private fun lavatories() {
        for (l in lavs.values) {
            val o = l.occupant
            if (o != null) {
                if (nowMs >= l.until && !l.still) {
                    o.occupied = true
                    if (beltSign) o.buckleAtMs = nowMs + 1_000 + (rnd.nextDouble() * 3_000).toLong()
                    l.occupant = null; l.locked = true
                }
            } else if (!beltSign && phase == FlightPhase.CRUISE && rnd.nextDouble() < 0.012) {
                val lav = A350.lavatory(l.id)
                val p = pax.values.filter { it.occupied && !it.gone && A350.zoneOf(it.seat.x) == A350.zoneOf(lav.x) && it.assist == null }.randomOrNull(rnd) ?: continue
                p.occupied = false
                l.occupant = p; l.until = nowMs + 8_000 + (rnd.nextDouble() * 16_000).toLong(); l.locked = rnd.nextDouble() < 0.9; l.visits++
            }
        }
    }

    private fun cartsStep() {
        if (phase != FlightPhase.CRUISE) { carts.forEach { it.inAisle = false }; return }
        for (c in carts) {
            if (c.returning) {
                c.pos -= STEP_MS / 1000.0 / Planner.RETURN_S_PER_ROW
                if (c.pos <= 0) { c.pos = 0.0; c.inAisle = false; c.returning = false }
            } else if (c.inAisle && !c.braked && forecastLevel == null) {
                c.pos += STEP_MS / 4_000.0
                if (c.pos >= c.rows.size - 1) c.pos = 0.0
            }
        }
    }

    private fun crewStep() {
        if (!beltSign) return
        for (c in Crew.members) {
            val cart = carts.firstOrNull { it.returning && ((it.id == "Cart 1" && c.role == CrewRole.CART_1) || (it.id == "Cart 2" && c.role == CrewRole.CART_2)) }
            if (cart != null) continue
            val at = crewSeatedAt[c.id] ?: continue
            if (nowMs >= at) crewSitting += c.id
        }
    }

    // ------------------------------------------------------------------ sensing and alerts

    private fun sensing() {
        val t = nowMs
        if (t % 2_000L == 0L) {
            for (p in pax.values) {
                if (!p.sharing || p.gone) continue
                if (p.heating) p.tempC += 0.6 else p.tempC = p.baseTemp + ((stableHash("n${p.id}${t / 2000}") % 7) - 3) / 10.0
                val a = thermal.record(p.id, t, p.tempC)
                if (a.level != null) alerts.raise(AlertType.DEVICE_OVERHEAT, a.level, Place(seat = p.id), t, value = p.tempC)
            }
        }
        val turbOn = forecastLevel != null && t in onsetMs..turbEndMs
        if (t % 1_000L == 0L && evacRun == null) {
            for (p in pax.values) {
                if (!p.sharing || p.gone) continue
                val z = A350.zoneOf(p.seat.x)
                val base = if (turbOn) when (z) { CabinZone.FORWARD -> 0.24; CabinZone.MID -> 0.27; CabinZone.AFT -> 0.36 } else 0.01
                val g = base + (stableHash("g${p.id}${t / 1000}") % 100) / 1000.0
                turb.record(p.id, t, g)
            }
            for ((z, zt) in turb.all(t)) {
                if (zt.level >= TurbulenceLevel.MODERATE) {
                    peakG[z] = max(peakG[z] ?: 0.0, zt.peakG)
                    alerts.raise(AlertType.TURBULENCE, if (zt.level == TurbulenceLevel.SEVERE) Severity.WARNING else Severity.CAUTION, Place(zone = z), t, value = zt.peakG)
                }
            }
        }
        if (beltSign && t % 1_000L == 0L && evacRun == null && phase != FlightPhase.PARKED) {
            val signAge = t - (lastSignOnMs ?: t)
            if (signAge >= 8_000) {
                for (z in CabinZone.entries) {
                    val open = pax.values.filter { !it.gone && A350.zoneOf(it.seat.x) == z && (!it.occupied || !it.buckled) && lavs.values.none { l -> l.occupant === it } }.map { it.id.toString() }.sorted()
                    if (open.isNotEmpty()) alerts.raise(AlertType.BELTS_OPEN, Severity.CAUTION, Place(zone = z), t, value = open.size.toDouble(), items = open)
                    else alerts.find(AlertType.BELTS_OPEN, Place(zone = z))?.let { alerts.resolve(it.id, t) }
                }
                for (l in lavs.values) {
                    if (l.occupant != null && !l.still) alerts.raise(AlertType.LAV_OCCUPIED_BELTS_ON, Severity.CAUTION, Place(lavatory = l.id), t)
                    else alerts.find(AlertType.LAV_OCCUPIED_BELTS_ON, Place(lavatory = l.id))?.let { alerts.resolve(it.id, t) }
                }
            }
        }
        if (beltSign && lastSignOnMs == null) lastSignOnMs = t
        if (!beltSign) lastSignOnMs = null
        for (l in lavs.values) if (l.still && !l.locked && t - l.stillSince >= LAV_STILL_MS) alerts.raise(AlertType.LAV_NO_MOVEMENT, Severity.CAUTION, Place(lavatory = l.id), t)
        if (uprightRequired && phase == FlightPhase.APPROACH) {
            val late = pax.values.filter { !it.gone && it.occupied && (it.reclined || it.trayDown) }.map { it.id.toString() }
            if (late.isNotEmpty()) alerts.raise(AlertType.SEAT_NOT_UPRIGHT, Severity.CAUTION, Place(), t, value = late.size.toDouble(), items = late)
            else alerts.find(AlertType.SEAT_NOT_UPRIGHT, Place())?.let { alerts.resolve(it.id, t) }
        }
        // turbulence plan, and the moment the cabin was secure
        if (forecastLevel != null && t < onsetMs) {
            val p = currentPlan()
            plan = p
            if (p.secure && securedAtMs == null) securedAtMs = t
        } else if (forecastLevel != null) {
            plan = currentPlan(urgent = true)
        }
        if (forecastLevel != null && t > turbEndMs + 3_000) alerts.resolveWhere(t) { it.type == AlertType.TURBULENCE }
    }

    private fun currentPlan(urgent: Boolean = false): TurbulencePlan {
        val open = pax.values.count { !it.gone && it.occupied && !it.buckled }
        val away = pax.values.count { !it.gone && !it.occupied }
        return Planner.plan(
            leadSeconds = max(0.0, (onsetMs - nowMs) / 1000.0),
            carts = carts.map { CartState(it.id, it.inAisle, it.row, it.rowsToGalley, it.returning) },
            hotDrinks = false,
            signOn = beltSign,
            beltsOpen = open,
            notSeated = away,
            lavatoriesOccupied = lavs.values.count { it.occupant != null },
            crewSeated = crewSitting.size,
            crewTotal = Crew.members.size,
            urgent = urgent,
            parkedCarts = parkedCarts,
        )
    }

    private fun nearestVolunteer(seat: SeatId): SeatId? {
        val s = A350.seat(seat)
        return pax.values.filter { it.volunteer && it.occupied && it.id != seat }.minByOrNull { abs(it.seat.x - s.x) + abs(it.seat.y - s.y) }?.id
    }

    private fun coolDown(seat: SeatId) {
        val p = pax[seat] ?: return
        p.heating = false
        p.tempC = p.baseTemp
        thermal.forget(seat)
    }

    // ------------------------------------------------------------------ cabin secure

    private fun openRound(kind: SecureKind) {
        if (secure != null) return
        secure = SecureRound(kind, nowMs)
        secureAck = false
        say(Crew.PURSER, "ALL", if (kind == SecureKind.BEFORE_LANDING) MessageKind.PURSER_PREPARE_LANDING else MessageKind.PURSER_PREPARE_DEPARTURE)
    }

    private fun readings(): CabinReadings = CabinReadings(
        seats = pax.mapValues { (_, p) -> SeatState(passenger = !p.gone, occupied = p.occupied, buckled = p.buckled, reclined = p.reclined, trayDown = p.trayDown) },
        openBins = emptySet(),
        occupiedLavatories = lavs.values.filter { it.occupant != null }.map { it.id }.toSet(),
        carts = carts.map { CartPosition(it.id, it.x, it.side, it.inAisle) },
        checkedEquipment = equipment.mapValues { it.value.toSet() },
    )

    private fun secureStep() {
        val r = secure ?: return
        val over = when (r.kind) {
            SecureKind.BEFORE_LANDING -> phase == FlightPhase.LANDING || phase == FlightPhase.TAXI_IN || phase == FlightPhase.PARKED
            SecureKind.BEFORE_TAKEOFF -> phase == FlightPhase.REJECTED_TAKEOFF || phase == FlightPhase.STOPPED || evacRun != null
        }
        if (over) {
            pastRounds += secureView(r)
            secure = null
            greenSince.clear()
            return
        }
        if (r.kind == SecureKind.BEFORE_TAKEOFF) {
            for (c in Crew.members) for (e in Crew.equipment(c.id)) {
                if (nowMs - equipmentFrom >= (400 + stableHash("eq${c.id}${e.name}") % 1_600)) equipment.getOrPut(c.id) { mutableSetOf() } += e
            }
        }
        val rd = readings()
        for (c in Crew.members) {
            if (c.id in r.reported) continue
            val list = CabinSecure.checklist(c.id, rd, r.kind)
            if (list.any { !it.ok }) { greenSince.remove(c.id); continue }
            val since = greenSince.getOrPut(c.id) { nowMs }
            if (nowMs - since >= 600 + stableHash("rep${c.id}") % 1_200) reportZone(c.id)
        }
        if (r.allZonesReported && r.cabinReadyAtMs == null) {
            val last = r.reported.values.max()
            if (nowMs - last >= 1_000) reportCabin()
        }
        val ready = r.cabinReadyAtMs
        if (ready != null && !secureAck && nowMs - ready >= 1_200) {
            secureAck = true
            say("FD", Crew.PURSER, MessageKind.FD_CABIN_RECEIVED)
        }
    }

    private fun secureView(r: SecureRound): SecureView {
        val rd = readings()
        return SecureView(r.kind, r.startedAtMs, r.reported, Crew.members.associate { it.id to CabinSecure.checklist(it.id, rd, r.kind) }, r.cabinReadyAtMs, secureAck)
    }

    // ------------------------------------------------------------------ deplaning and boarding

    private fun startDeplaning() {
        val order = pax.values.filter { !it.gone }.sortedBy { it.seat.x }
        order.forEachIndexed { i, p -> p.exitAtMs = nowMs + 1_000 + i * 110L }
        for (p in order) {
            if (!p.forgetPocket) tracker.take("P-${p.id}")
        }
    }

    private fun leave(p: Pax) {
        p.gone = true
        p.occupied = false
        p.buckled = false
        p.exitAtMs = null
        val door = if (p.seat.x < 18.0) "L1" else "L2"
        if (!p.forgetBag) tracker.takeBagsOf(p.id) // the owner took their bag with them
        tracker.ownerLeft(p.id, door, nowMs)
    }

    private fun belongingsStep() {
        if (nowMs % 1_000L != 0L) return
        tracker.step(nowMs)
        for (it in tracker.left) {
            if (it.state == LeftState.LEFT && !it.collected && nowMs - it.leftAtMs > 3_000) tracker.collect(it.id)
            if (it.state == LeftState.COMING_BACK) {
                val answered = it.contacts.lastOrNull()?.atMs ?: continue
                if (nowMs - answered >= 6_000) tracker.handOver(it.id)
            }
        }
    }

    private fun reboard() {
        for (p in pax.values) {
            p.gone = false; p.occupied = true; p.buckled = true; p.straggler = false; p.exitAtMs = null; p.buckleAtMs = null; p.returnAtMs = null
            p.unwell = false; p.help = null; p.heating = false; p.tempC = p.baseTemp; p.reclined = false; p.trayDown = false
        }
        lavs.values.forEach { it.occupant = null; it.still = false; it.locked = true }
        equipment.clear()
        equipmentFrom = nowMs
        manualSign = true
        openRound(SecureKind.BEFORE_TAKEOFF)
    }

    // ------------------------------------------------------------------ evacuation

    private fun occupants(): List<Occupant> = pax.values.filter { !it.gone }.map { p ->
        val lav = lavs.values.firstOrNull { it.occupant === p }
        when {
            lav != null -> A350.lavatory(lav.id).let { Occupant("lav${lav.id}", null, it.x, it.y, p.assist) }
            p.occupied -> Occupant(p.id.toString(), p.id, p.seat.x, p.seat.y, p.assist)
            else -> Occupant(p.id.toString(), p.id, p.seat.x - 0.25, p.seat.side.sign * A350.aisleY(p.seat.x), p.assist)
        }
    }

    private fun startEvacuation(scenario: Scenario) {
        val people = Evacuation.people(occupants())
        Evacuation.assignDoors(people, scenario.blocked, Strategy.LIVE)
        evacRun = EvacuationRun(people, scenario, live = true, startMs = nowMs)
        evacLastStep = nowMs
        alerts.raise(AlertType.EVACUATION, Severity.WARNING, Place(), nowMs)
        say("FD", "ALL", MessageKind.FD_EVACUATE, listOf(scenario.name))
        cap(CaptionKey.EVACUATE)
    }

    private fun evacuationStep() {
        val run = evacRun ?: return
        if (evacDoneMs == null && nowMs - evacLastStep >= 500) {
            evacLastStep = nowMs
            if (run.step(nowMs)) {
                evacDoneMs = nowMs
                alerts.resolveWhere(nowMs) { it.type == AlertType.EVACUATION }
                val s = run.result(Strategy.LIVE, 0).seconds
                cap(CaptionKey.EVAC_DONE, run.people.size.toString(), formatMinSec(s), formatMinSec(evacPlan?.ours?.seconds ?: s))
            }
        }
        val done = evacDoneMs
        if (done != null && nowMs - done >= RESTART_AFTER_MS) reset()
    }

    private fun incidentsStep() {
        for (a in alerts.all) if (!a.isActive && a.type.incident && reportedAlertIds.add(a.id)) incidents += IncidentReport(a, a.place.assignee, sent = false)
        for (i in incidents.indices) if (!incidents[i].sent && nowMs - incidents[i].alert.updatedAtMs >= 20_000) incidents[i] = incidents[i].copy(sent = true)
    }

    // ------------------------------------------------------------------ snapshot

    fun snapshot(): DemoSnapshot {
        val run = evacRun
        val zoneTurb = turb.all(nowMs)
        val zones = zoneTurb.mapValues { it.value.level }
        return DemoSnapshot(
            nowMs = nowMs,
            phase = phase,
            altitudeFt = instruments.data.altitudeFt.roundToInt(),
            flight = instruments.data,
            beltSign = beltSign,
            critical = uprightRequired || alerts.active.any { it.type == AlertType.TURBULENCE },
            chapter = chapter,
            caption = caption,
            passengers = pax.values.map { p ->
                PassengerView(
                    seat = p.id, occupied = p.occupied && !p.gone, buckled = p.buckled, activity = if (p.gone) Activity.AWAY else ActivityInference.infer(signals(p)),
                    sharing = p.sharing, temperatureC = if (p.sharing) p.tempC else null,
                    thermal = alerts.active.firstOrNull { it.type == AlertType.DEVICE_OVERHEAT && it.place.seat == p.id }?.severity,
                    help = p.help, assist = p.assist, unwell = p.unwell, reclined = p.reclined, trayDown = p.trayDown, doNotDisturb = p.dnd,
                    medicalVolunteer = p.volunteer, gone = p.gone,
                )
            },
            crew = Crew.members.map { c ->
                val door = A350.door("${c.side.prefix}${c.door}")
                val zone = Crew.zone(c.id)
                val seated = c.id in crewSitting
                val x = when {
                    run != null -> door.x + if (c.door == 4) -0.7 else 0.7
                    seated -> door.x + if (c.door == 4) -0.55 else 0.55
                    else -> (zone.fromX.coerceAtLeast(0.5) + zone.toX.coerceAtMost(50.0)) / 2 + 2 * kotlin.math.sin(nowMs / 5_000.0 + c.door)
                }
                val y = if (seated || run != null) c.side.sign * 2.2 else c.side.sign * A350.aisleY(x)
                CrewView(c.id, x, y, seated)
            },
            carts = carts.map { CartView(it.id, it.x, it.y, it.inAisle, it.braked, it.returning) },
            lavatories = lavs.values.map { LavatoryView(it.id, it.occupant != null, it.locked, it.still, it.visits) },
            alerts = alerts.active,
            log = alerts.history.take(60),
            messages = messages.toList(),
            turbulence = TurbulenceView(forecastLevel, forecastLevel?.let { (onsetMs - nowMs) / 1000.0 }, plan, zones, securedAtMs?.let { (onsetMs - it) / 1000.0 }, zoneTurb.mapValues { it.value.peakG }),
            secure = secure?.let { secureView(it) },
            equipment = equipment.mapValues { it.value.toSet() },
            left = tracker.left,
            evacuation = run?.let { r ->
                EvacuationView(
                    elapsedS = r.elapsedSeconds(evacDoneMs ?: nowMs), out = r.outCount, total = r.people.size, perDoor = r.count.toMap(), blocked = r.blocked.toSet(),
                    people = r.people.map { EvacueeView(it.seat, it.x, it.y, it.door, it.isOut) }, predictedS = evacPlan?.ours?.seconds ?: 0.0,
                    finishedS = evacDoneMs?.let { r.result(Strategy.LIVE, 0).seconds },
                )
            },
            evacPlan = evacPlan,
            report = ArrivalReport(
                passengers = pax.size,
                lavatoryVisits = lavs.mapValues { it.value.visits },
                cleaning = CleaningPlanner.plan(unwellSeats, pax.keys, lavs.mapValues { it.value.visits }, keptLav),
                left = tracker.left,
                unwell = unwellSeats.toList(),
                turbulence = turbReports.toList(),
                incidents = incidents.toList(),
                secureRounds = pastRounds.toList() + listOfNotNull(secure?.let { secureView(it) }),
                evacuationS = evacDoneMs?.let { run?.result(Strategy.LIVE, 0)?.seconds },
            ),
            doorsArmed = doorsArmed.toMap(),
        )
    }

    companion object {
        const val STEP_MS = 100L
        const val LAV_STILL_MS = 10_000L
        const val RESTART_AFTER_MS = 14_000L
    }
}

private fun <T> List<T>.randomOrNull(r: Random): T? = if (isEmpty()) null else this[r.nextInt(size)]

fun DemoSnapshot.alertById(id: Int): Alert? = alerts.firstOrNull { it.id == id }
