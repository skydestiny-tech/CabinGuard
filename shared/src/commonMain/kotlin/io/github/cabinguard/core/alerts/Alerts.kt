package io.github.cabinguard.core.alerts

import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.CabinZone
import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.cabin.SeatId

/** Ordered from least to most severe. */
enum class Severity { CAUTION, WARNING }

/**
 * @param safety safety alerts reach the crew even in critical phases (take-off, landing, turbulence).
 * @param incident closing the alert drafts an incident report for the safety office.
 */
enum class AlertType(val safety: Boolean, val incident: Boolean = false) {
    DEVICE_OVERHEAT(safety = true, incident = true),
    SMOKE_REPORT(safety = true, incident = true),
    MEDICAL(safety = true, incident = true),
    ASSISTANCE(safety = false),
    TURBULENCE(safety = true),
    LAV_NO_MOVEMENT(safety = true, incident = true),
    LAV_OCCUPIED_BELTS_ON(safety = true),
    BELTS_OPEN(safety = true),
    SEAT_NOT_UPRIGHT(safety = true),
    BIN_OPEN(safety = true),
    ILLNESS(safety = false, incident = true),
    DOOR_ARMED_AT_GATE(safety = true),
    ITEM_LEFT(safety = false),
    EVACUATION(safety = true),
}

enum class AlertStatus { OPEN, ACKNOWLEDGED, RESOLVED }

/** Where the crew needs to go. Exactly one of the fields is usually set. */
data class Place(val seat: SeatId? = null, val lavatory: Char? = null, val zone: CabinZone? = null, val door: String? = null) {
    /** Crew member who works the nearest door on that aisle side. */
    val assignee: String
        get() = when {
            door != null -> door
            seat != null -> Crew.forSeat(seat).id
            lavatory != null -> Crew.forLavatory(lavatory).id
            zone != null -> Crew.forZone(zone).id
            else -> Crew.PURSER
        }

    val x: Double?
        get() = seat?.let { A350.seat(it).x } ?: lavatory?.let { A350.lavatory(it).x } ?: zone?.let { (it.x0 + it.x1) / 2 } ?: door?.let { A350.door(it).x }

    override fun toString(): String = seat?.toString() ?: lavatory?.let { "Lav $it" } ?: zone?.name ?: door ?: "Cabin"
}

/**
 * One alert. [value] carries the measured number where there is one (°C, people, seconds), [items] the seats or
 * objects concerned. Text is produced by the UI, so every platform and language words it its own way.
 */
data class Alert(
    val id: Int,
    val type: AlertType,
    val severity: Severity,
    val place: Place,
    val raisedAtMs: Long,
    val updatedAtMs: Long,
    val status: AlertStatus = AlertStatus.OPEN,
    val acknowledgedAtMs: Long? = null,
    val value: Double? = null,
    val items: List<String> = emptyList(),
) {
    val isActive: Boolean get() = status != AlertStatus.RESOLVED

    /** In a critical phase only safety alerts and warnings come through; the rest waits until the cabin is quiet. */
    fun heldInCriticalPhase(critical: Boolean): Boolean = critical && !type.safety && severity != Severity.WARNING
}

data class LogEntry(val atMs: Long, val alertType: AlertType?, val severity: Severity?, val event: LogEvent, val place: Place?)

enum class LogEvent { RAISED, ESCALATED, ACKNOWLEDGED, RESOLVED }

/**
 * The alert ledger. Raising an alert that is already active for the same type and place updates it instead of
 * creating a duplicate; a higher severity re-opens it so nobody misses the escalation.
 */
class AlertBook {
    private var nextId = 1
    private val alerts = mutableListOf<Alert>()
    private val log = ArrayDeque<LogEntry>()

    val all: List<Alert> get() = alerts.toList()

    val active: List<Alert>
        get() = alerts.filter { it.isActive }.sortedWith(compareByDescending<Alert> { it.severity }.thenBy { it.raisedAtMs })

    val history: List<LogEntry> get() = log.toList()

    fun find(type: AlertType, place: Place): Alert? = alerts.lastOrNull { it.type == type && it.place == place && it.isActive }

    fun raise(type: AlertType, severity: Severity, place: Place, nowMs: Long, value: Double? = null, items: List<String> = emptyList()): Alert {
        val existing = find(type, place)
        if (existing != null) {
            val escalated = severity > existing.severity
            val updated = existing.copy(
                severity = maxOf(severity, existing.severity),
                updatedAtMs = nowMs,
                value = value ?: existing.value,
                items = items.ifEmpty { existing.items },
                status = if (escalated) AlertStatus.OPEN else existing.status,
            )
            replace(updated)
            if (escalated) note(LogEntry(nowMs, type, updated.severity, LogEvent.ESCALATED, place))
            return updated
        }
        val a = Alert(nextId++, type, severity, place, nowMs, nowMs, value = value, items = items)
        alerts += a
        note(LogEntry(nowMs, type, severity, LogEvent.RAISED, place))
        return a
    }

    fun acknowledge(id: Int, nowMs: Long) {
        val a = alerts.firstOrNull { it.id == id && it.status == AlertStatus.OPEN } ?: return
        replace(a.copy(status = AlertStatus.ACKNOWLEDGED, updatedAtMs = nowMs, acknowledgedAtMs = a.acknowledgedAtMs ?: nowMs))
        note(LogEntry(nowMs, a.type, a.severity, LogEvent.ACKNOWLEDGED, a.place))
    }

    fun resolve(id: Int, nowMs: Long): Alert? {
        val a = alerts.firstOrNull { it.id == id && it.isActive } ?: return null
        val r = a.copy(status = AlertStatus.RESOLVED, updatedAtMs = nowMs)
        replace(r)
        note(LogEntry(nowMs, a.type, a.severity, LogEvent.RESOLVED, a.place))
        return r
    }

    fun resolveWhere(nowMs: Long, predicate: (Alert) -> Boolean): List<Alert> =
        alerts.filter { it.isActive && predicate(it) }.mapNotNull { resolve(it.id, nowMs) }

    private fun replace(a: Alert) {
        val i = alerts.indexOfFirst { it.id == a.id }
        alerts[i] = a
    }

    private fun note(e: LogEntry) {
        log.addFirst(e)
        while (log.size > 300) log.removeLast()
    }
}
