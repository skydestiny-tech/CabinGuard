package io.github.cabinguard.core.cabin

import kotlin.math.abs

/** A passenger seat such as `45A`. */
data class SeatId(val row: Int, val letter: Char) : Comparable<SeatId> {
    init {
        require(row > 0) { "Row must be positive: $row" }
        require(letter in 'A'..'K') { "Unsupported seat letter: $letter" }
    }

    override fun compareTo(other: SeatId): Int = compareValuesBy(this, other, SeatId::row, SeatId::letter)

    override fun toString(): String = "$row$letter"

    companion object {
        private val pattern = Regex("""^\s*(\d{1,3})\s*([A-Ka-k])\s*$""")

        /** Parses text like `45A` or `45 a`; returns `null` for anything else. */
        fun parse(text: String): SeatId? {
            val match = pattern.matchEntire(text) ?: return null
            val row = match.groupValues[1].toInt()
            if (row <= 0) return null
            return SeatId(row, match.groupValues[2].uppercase().first())
        }
    }
}

enum class Side(val prefix: Char, val sign: Int) { LEFT('L', -1), RIGHT('R', 1) }

/** Seat geometry per class. Positions are metres: x along the cabin from door 1, y across (left negative). */
enum class CabinClass(
    val code: Char,
    val configuration: String,
    val letters: String,
    val ys: List<Double>,
    val pitch: Double,
    val depth: Double,
) {
    BUSINESS('J', "1-2-1", "ADGK", listOf(-2.05, -0.55, 0.55, 2.05), 1.7, 1.25),
    PREMIUM('W', "2-4-2", "ACDEFGHK", listOf(-2.3, -1.78, -0.86, -0.29, 0.29, 0.86, 1.78, 2.3), 0.97, 0.62),
    ECONOMY('Y', "3-3-3", "ABCDEFGHK", listOf(-2.36, -1.9, -1.44, -0.46, 0.0, 0.46, 1.44, 1.9, 2.36), 0.79, 0.55),
}

/** Longitudinal zones used for turbulence and climate, with their x range. */
enum class CabinZone(val x0: Double, val x1: Double) {
    FORWARD(-1.0, 17.6),
    MID(17.6, 33.5),
    AFT(33.5, 51.0),
}

data class Seat(val id: SeatId, val cabinClass: CabinClass, val x: Double, val y: Double) {
    val row: Int get() = id.row

    /** Aisle side the seat is served from. The centre seat of a 3-3-3 row counts as right. */
    val side: Side get() = if (y < 0) Side.LEFT else Side.RIGHT
}

data class Door(val number: Int, val side: Side, val x: Double) {
    val id: String = "${side.prefix}$number"
    val y: Double = side.sign * 2.55
}

data class Lavatory(val id: Char, val door: Int, val x: Double, val y: Double) {
    val side: Side get() = if (y < 0) Side.LEFT else Side.RIGHT
}

data class OverheadBin(val id: String, val rows: List<Int>, val position: Char, val x0: Double, val x1: Double, val y: Double)

data class CabinSection(val key: String, val cabinClass: CabinClass, val rows: IntRange)

/**
 * A twin-aisle, 312-seat three-class cabin modelled on an A350-900 in airline service:
 * 32 business (1-2-1), 24 premium economy (2-4-2) and 256 economy (3-3-3) in two cabins, eight type A doors.
 * Row numbers, lavatory and galley positions are simplified.
 */
object A350 {
    private data class Block(val cabinClass: CabinClass, val rows: IntRange, val x0: Double, val only: Map<Int, String> = emptyMap())

    private val blocks = listOf(
        Block(CabinClass.BUSINESS, 1..8, 2.6),
        Block(CabinClass.PREMIUM, 21..23, 19.7),
        Block(CabinClass.ECONOMY, 31..42, 23.2, only = mapOf(42 to "ABHK")),
        Block(CabinClass.ECONOMY, 43..59, 34.7),
    )

    val sections: List<CabinSection> = listOf(
        CabinSection("J", CabinClass.BUSINESS, 1..8),
        CabinSection("W", CabinClass.PREMIUM, 21..23),
        CabinSection("Y1", CabinClass.ECONOMY, 31..42),
        CabinSection("Y2", CabinClass.ECONOMY, 43..59),
    )

    /** x of each row's seat centre. */
    val rowX: Map<Int, Double>

    val seats: List<Seat>

    init {
        val xs = mutableMapOf<Int, Double>()
        val list = mutableListOf<Seat>()
        for (b in blocks) {
            val c = b.cabinClass
            for (r in b.rows) {
                val x = b.x0 + (r - b.rows.first) * c.pitch + c.depth / 2
                xs[r] = x
                c.letters.forEachIndexed { i, letter ->
                    val only = b.only[r]
                    if (only == null || letter in only) list += Seat(SeatId(r, letter), c, x, c.ys[i])
                }
            }
        }
        rowX = xs
        seats = list
    }

    val rows: List<Int> = rowX.keys.sorted()

    private val byId: Map<SeatId, Seat> = seats.associateBy { it.id }

    fun seat(id: SeatId): Seat = byId.getValue(id)

    fun seatOrNull(id: SeatId): Seat? = byId[id]

    val exitX: List<Double> = listOf(0.0, 18.1, 33.5, 48.7)

    val doors: List<Door> = (1..4).flatMap { n -> listOf(Door(n, Side.LEFT, exitX[n - 1]), Door(n, Side.RIGHT, exitX[n - 1])) }

    fun door(id: String): Door = doors.first { it.id == id }

    val lavatories: List<Lavatory> = listOf(
        Lavatory('A', 1, 1.575, -2.0), Lavatory('B', 1, 1.575, 2.0),
        Lavatory('C', 2, 16.85, -2.0), Lavatory('D', 2, 16.85, 2.0),
        Lavatory('E', 3, 32.35, -0.6), Lavatory('F', 3, 32.35, 0.6),
        Lavatory('G', 4, 50.05, -1.925), Lavatory('H', 4, 50.05, 1.925),
    )

    val bins: List<OverheadBin> = buildList {
        for (s in sections) {
            val rs = rows.filter { it in s.rows }
            val step = when (s.cabinClass) { CabinClass.BUSINESS -> 1; CabinClass.PREMIUM -> 3; CabinClass.ECONOMY -> 2 }
            val positions = if (s.cabinClass == CabinClass.BUSINESS) "LR" else "LCR"
            val d = s.cabinClass.depth
            for (i in rs.indices step step) {
                val group = rs.subList(i, minOf(rs.size, i + step))
                val gx = group.map { rowX.getValue(it) }
                for (p in positions) {
                    val y = when (p) { 'L' -> -2.12; 'R' -> 2.12; else -> 0.0 }
                    add(OverheadBin("${group.first()}$p", group, p, gx.min() - d / 2 - 0.08, gx.max() + d / 2 + 0.08, y))
                }
            }
        }
    }

    fun section(row: Int): CabinSection = sections.first { row in it.rows }

    fun zoneOf(x: Double): CabinZone = CabinZone.entries.firstOrNull { x >= it.x0 && x < it.x1 } ?: CabinZone.AFT

    fun zoneOf(seat: SeatId): CabinZone = zoneOf(seat(seat).x)

    /** y of the aisle centre line at x (the aisles move with the seat blocks). */
    fun aisleY(x: Double): Double = when {
        x < 15 -> 1.0
        x < 26 -> 1.32
        else -> 0.95
    }

    fun nearestDoorNumber(x: Double): Int = exitX.indices.minBy { abs(exitX[it] - x) } + 1

    /** The door a passenger in this seat would normally use: nearest door on their aisle side. */
    fun nearestDoor(seat: SeatId): Door {
        val s = seat(seat)
        return door("${s.side.prefix}${nearestDoorNumber(s.x)}")
    }

    /** The bin above the seat: the bin the passenger's bag should be in. */
    fun binFor(seat: SeatId): OverheadBin? {
        val s = seat(seat)
        var p = when {
            s.y < -1.2 -> 'L'
            s.y > 1.2 -> 'R'
            else -> 'C'
        }
        if (s.cabinClass == CabinClass.BUSINESS && p == 'C') p = if (s.y < 0) 'L' else 'R'
        return bins.firstOrNull { s.row in it.rows && it.position == p }
    }

    fun bin(id: String): OverheadBin? = bins.firstOrNull { it.id == id }

    fun lavatory(id: Char): Lavatory = lavatories.first { it.id == id }
}
