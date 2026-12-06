package io.github.cabinguard.core.demo

import io.github.cabinguard.core.alerts.Alert
import io.github.cabinguard.core.alerts.LogEntry
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.belongings.LeftItem
import io.github.cabinguard.core.cabin.CabinZone
import io.github.cabinguard.core.cabin.Equipment
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.evacuation.Assist
import io.github.cabinguard.core.evacuation.EvacPlan
import io.github.cabinguard.core.hygiene.CleaningStep
import io.github.cabinguard.core.secure.CheckLine
import io.github.cabinguard.core.secure.SecureKind
import io.github.cabinguard.core.sensing.Activity
import io.github.cabinguard.core.sensing.TurbulenceLevel
import io.github.cabinguard.core.turbulence.TurbulencePlan

enum class FlightPhase(val beltSign: Boolean, val critical: Boolean, val airborne: Boolean) {
    CRUISE(false, false, true),
    DESCENT(false, false, true),
    APPROACH(true, true, true),
    LANDING(true, true, false),
    TAXI_IN(true, true, false),
    PARKED(false, false, false),
    TAKEOFF_ROLL(true, true, false),
    REJECTED_TAKEOFF(true, true, false),
    STOPPED(true, true, false),
}

enum class HelpKind { MEDICAL, SMOKE, OTHER }

/** Chapters of the demo flight, with the second they start at. */
enum class Chapter(val startS: Double) {
    PHONE_HEAT(0.0),
    TURBULENCE(46.0),
    LAVATORY(94.0),
    MEDICAL(119.0),
    LANDING(144.0),
    DEPLANING(198.0),
    EVACUATION(245.0),
}

/** What the narrator says. The UI words it in the user's language from the key and the arguments. */
enum class CaptionKey {
    NIGHT_CRUISE, OVERHEAT_START, OVERHEAT_CAUTION, OVERHEAT_WARNING, OVERHEAT_SECURED,
    TURB_FORECAST, TURB_SECURE, TURB_ONSET, TURB_REPORT,
    LAV_UNLOCKED, LAV_STILL, LAV_OK,
    MEDICAL_CALL, ILLNESS,
    DESCENT, BELTS_CHECK, CABIN_SECURE_LANDING, TOUCHDOWN, DOOR_ARMED,
    DEPLANING, ITEM_LEFT, CLEANING, BELONGINGS_SUMMARY,
    BOARDING, CABIN_SECURE_TAKEOFF, TAKEOFF, REJECTED, EVAC_PLAN, EVACUATE, EVAC_DONE,
}

data class Caption(val key: CaptionKey, val args: List<String> = emptyList())

enum class MessageKind {
    FD_TURBULENCE, FD_DESCENT, FD_TAKEOFF_SEATS, FD_AT_STATIONS, FD_EVACUATE, FD_CABIN_RECEIVED,
    PURSER_PREPARE_LANDING, PURSER_PREPARE_DEPARTURE, PURSER_DISARM, PURSER_ARM, ZONE_SECURE, CABIN_SECURE,
}

/** A message between crew, panel and flight deck. [from]/[to] are crew ids, `FD` or `ALL`. */
data class CrewMessage(val atMs: Long, val from: String, val to: String, val kind: MessageKind, val args: List<String> = emptyList())

data class PassengerView(
    val seat: SeatId,
    val occupied: Boolean,
    val buckled: Boolean,
    val activity: Activity,
    val sharing: Boolean,
    val temperatureC: Double?,
    val thermal: Severity?,
    val help: HelpKind?,
    val assist: Assist?,
    val unwell: Boolean,
    val reclined: Boolean,
    val trayDown: Boolean,
    val doNotDisturb: Boolean,
    val medicalVolunteer: Boolean,
    val gone: Boolean,
)

data class CrewView(val id: String, val x: Double, val y: Double, val seated: Boolean)

data class CartView(val id: String, val x: Double, val y: Double, val inAisle: Boolean, val braked: Boolean, val returning: Boolean)

data class LavatoryView(val id: Char, val occupied: Boolean, val locked: Boolean, val still: Boolean, val visits: Int)

data class EvacueeView(val seat: SeatId?, val x: Double, val y: Double, val door: String, val out: Boolean)

data class EvacuationView(
    val elapsedS: Double,
    val out: Int,
    val total: Int,
    val perDoor: Map<String, Int>,
    val blocked: Set<String>,
    val people: List<EvacueeView>,
    val predictedS: Double,
    val finishedS: Double?,
)

data class SecureView(
    val kind: SecureKind,
    val startedAtMs: Long,
    val reported: Map<String, Long>,
    val checklists: Map<String, List<CheckLine>>,
    val cabinReadyAtMs: Long?,
    val acknowledged: Boolean,
)

data class TurbulenceView(
    val forecastLevel: TurbulenceLevel?,
    val secondsToOnset: Double?,
    val plan: TurbulencePlan?,
    val zones: Map<CabinZone, TurbulenceLevel>,
    /** Seconds the cabin was secure before onset, once known. */
    val secureAheadS: Double?,
    /** Median peak deviation from 1 g reported by the phones in each zone. */
    val zonePeakG: Map<CabinZone, Double> = emptyMap(),
)

data class TurbulenceReport(val level: TurbulenceLevel, val durationS: Double, val secureAheadS: Double?, val peakG: Map<CabinZone, Double>, val cartsSecured: Int, val carts: Int, val crewSeated: Int)

data class IncidentReport(val alert: Alert, val crew: String, val sent: Boolean)

data class ArrivalReport(
    val passengers: Int,
    val lavatoryVisits: Map<Char, Int>,
    val cleaning: List<CleaningStep>,
    val left: List<LeftItem>,
    val unwell: List<SeatId>,
    val turbulence: List<TurbulenceReport>,
    val incidents: List<IncidentReport>,
    val secureRounds: List<SecureView>,
    val evacuationS: Double?,
)

/** Everything the screens need, at one moment. Immutable: the UI never sees the simulator's internals. */
data class DemoSnapshot(
    val nowMs: Long,
    val phase: FlightPhase,
    val altitudeFt: Int,
    /** The avionics' own values: vertical speed, engines, speeds, cabin pressure, gear. */
    val flight: io.github.cabinguard.core.flight.FlightData = io.github.cabinguard.core.flight.FlightData.CRUISE,
    val beltSign: Boolean,
    val critical: Boolean,
    val chapter: Chapter,
    val caption: Caption,
    val passengers: List<PassengerView>,
    val crew: List<CrewView>,
    val carts: List<CartView>,
    val lavatories: List<LavatoryView>,
    val alerts: List<Alert>,
    val log: List<LogEntry>,
    val messages: List<CrewMessage>,
    val turbulence: TurbulenceView,
    val secure: SecureView?,
    val equipment: Map<String, Set<Equipment>>,
    val left: List<LeftItem>,
    val evacuation: EvacuationView?,
    val evacPlan: EvacPlan?,
    val report: ArrivalReport,
    val doorsArmed: Map<String, Boolean>,
)
