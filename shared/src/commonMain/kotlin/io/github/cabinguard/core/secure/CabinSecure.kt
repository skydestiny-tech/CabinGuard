package io.github.cabinguard.core.secure

import io.github.cabinguard.core.cabin.Crew
import io.github.cabinguard.core.cabin.Equipment
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.cabin.Side

/** What the seat sensors say about one seat. */
data class SeatState(
    val passenger: Boolean,
    val occupied: Boolean,
    val buckled: Boolean,
    val reclined: Boolean = false,
    val trayDown: Boolean = false,
)

data class CartPosition(val id: String, val x: Double, val side: Side, val inAisle: Boolean)

/** Everything the cabin-secure check reads, at one moment. */
data class CabinReadings(
    val seats: Map<SeatId, SeatState>,
    val openBins: Set<String>,
    val occupiedLavatories: Set<Char>,
    val carts: List<CartPosition>,
    val checkedEquipment: Map<String, Set<Equipment>>,
)

enum class SecureItem { BELTS, UPRIGHT, BINS, LAVATORIES, CARTS, EQUIPMENT }

/** One line of a zone checklist; [open] lists the seats, bins, lavatories or items still to fix. */
data class CheckLine(val item: SecureItem, val open: List<String>) {
    val ok: Boolean get() = open.isEmpty()
}

enum class SecureKind { BEFORE_TAKEOFF, BEFORE_LANDING }

object CabinSecure {
    /** The checklist for one crew member's zone, filled in by the sensors. */
    fun checklist(crewId: String, r: CabinReadings, kind: SecureKind): List<CheckLine> {
        val z = Crew.zone(crewId)
        val belts = mutableListOf<String>()
        val upright = mutableListOf<String>()
        for (s in z.seats) {
            val st = r.seats[s.id] ?: continue
            if (!st.passenger) continue
            if (!st.occupied || !st.buckled) belts += s.id.toString()
            if (st.occupied && (st.reclined || st.trayDown)) upright += s.id.toString()
        }
        val bins = z.bins.filter { it.id in r.openBins }.map { it.id }
        val lavs = z.lavatories.filter { it.id in r.occupiedLavatories }.map { "Lav ${it.id}" }
        val carts = r.carts.filter { it.inAisle && it.side == z.crew.side && it.x >= z.fromX && it.x < z.toX }.map { it.id }
        val lines = mutableListOf(
            CheckLine(SecureItem.BELTS, belts),
            CheckLine(SecureItem.UPRIGHT, upright),
            CheckLine(SecureItem.BINS, bins),
            CheckLine(SecureItem.LAVATORIES, lavs),
            CheckLine(SecureItem.CARTS, carts),
        )
        if (kind == SecureKind.BEFORE_TAKEOFF) {
            val have = r.checkedEquipment[crewId].orEmpty()
            lines += CheckLine(SecureItem.EQUIPMENT, Crew.equipment(crewId).filter { it !in have }.map { it.name })
        }
        return lines
    }
}

/**
 * One cabin-secure round: every crew member reports their zone (only when every line is green),
 * then the purser reports the cabin to the flight deck.
 */
class SecureRound(val kind: SecureKind, val startedAtMs: Long) {
    private val reports = linkedMapOf<String, Long>()

    var cabinReadyAtMs: Long? = null
        private set

    val reported: Map<String, Long> get() = reports.toMap()

    val allZonesReported: Boolean get() = reports.size == Crew.members.size

    /** Returns false (and records nothing) if a line of the checklist is still open. */
    fun reportZone(crewId: String, checklist: List<CheckLine>, nowMs: Long): Boolean {
        if (crewId in reports || checklist.any { !it.ok }) return false
        reports[crewId] = nowMs
        return true
    }

    /** The purser's report to the flight deck; only possible once all eight zones are in. */
    fun reportCabin(nowMs: Long): Boolean {
        if (!allZonesReported || cabinReadyAtMs != null) return false
        cabinReadyAtMs = nowMs
        return true
    }
}
