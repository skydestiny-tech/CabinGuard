package io.github.cabinguard.core.hygiene

import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.SeatId
import kotlin.math.abs
import kotlin.math.ceil

enum class CleaningTask(val minutesPerUnit: Double) {
    /** Seats around a passenger who reported feeling unwell: disinfect first. */
    CONTACT_ZONE(1.5),

    /** Lavatories, busiest first; the one kept for the unwell passenger before all others. */
    LAVATORIES(6.0),

    /** Seats somebody sat in. */
    USED_SEATS(0.6),

    /** Seats nobody sat in get a visual check only. */
    UNUSED_SEATS(0.15),
}

data class CleaningStep(val priority: Int, val task: CleaningTask, val units: List<String>) {
    fun minutes(teamSize: Int): Int = maxOf(if (units.isEmpty()) 0 else 1, ceil(units.size * task.minutesPerUnit / teamSize).toInt())
}

/** Orders the turnaround cleaning from what the sensors saw during the flight, before the cleaners board. */
object CleaningPlanner {
    const val CONTACT_ROWS = 2

    /** Seats within [CONTACT_ROWS] rows of an unwell passenger, in the same cabin. */
    fun contactSeats(unwell: Collection<SeatId>): Set<SeatId> = buildSet {
        for (u in unwell) {
            val sec = A350.section(u.row)
            A350.seats.filter { abs(it.row - u.row) <= CONTACT_ROWS && it.row in sec.rows }.forEach { add(it.id) }
        }
    }

    fun plan(unwell: Collection<SeatId>, usedSeats: Set<SeatId>, lavatoryVisits: Map<Char, Int>, keptLavatory: Char?): List<CleaningStep> {
        val contact = contactSeats(unwell)
        val lavs = A350.lavatories.map { it.id }.sortedWith(compareByDescending<Char> { it == keptLavatory }.thenByDescending { lavatoryVisits[it] ?: 0 })
        val used = usedSeats - contact
        val unused = A350.seats.map { it.id }.filter { it !in usedSeats && it !in contact }
        return listOfNotNull(
            if (contact.isNotEmpty()) CleaningStep(1, CleaningTask.CONTACT_ZONE, contact.sorted().map { it.toString() }) else null,
            CleaningStep(2, CleaningTask.LAVATORIES, lavs.map { "Lav $it" }),
            CleaningStep(3, CleaningTask.USED_SEATS, used.sorted().map { it.toString() }),
            CleaningStep(4, CleaningTask.UNUSED_SEATS, unused.sorted().map { it.toString() }),
        )
    }
}
