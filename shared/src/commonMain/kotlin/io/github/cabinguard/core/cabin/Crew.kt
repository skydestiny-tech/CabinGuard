package io.github.cabinguard.core.cabin

enum class CrewRole { PURSER, BUSINESS, CART_1, MID_CABIN, CART_2 }

/** A cabin crew member, named after the door they are responsible for (L1 ... R4). */
data class CrewMember(val id: String, val door: Int, val side: Side, val role: CrewRole)

/** The seats, bins and lavatories one crew member looks after: their door, their aisle side. */
data class CrewZone(
    val crew: CrewMember,
    val fromX: Double,
    val toX: Double,
    val seats: List<Seat>,
    val bins: List<OverheadBin>,
    val lavatories: List<Lavatory>,
) {
    val rows: IntRange? = if (seats.isEmpty()) null else seats.minOf { it.row }..seats.maxOf { it.row }
}

object Crew {
    val members: List<CrewMember> = listOf(
        CrewMember("L1", 1, Side.LEFT, CrewRole.PURSER),
        CrewMember("R1", 1, Side.RIGHT, CrewRole.BUSINESS),
        CrewMember("L2", 2, Side.LEFT, CrewRole.CART_1),
        CrewMember("R2", 2, Side.RIGHT, CrewRole.CART_1),
        CrewMember("L3", 3, Side.LEFT, CrewRole.MID_CABIN),
        CrewMember("R3", 3, Side.RIGHT, CrewRole.MID_CABIN),
        CrewMember("L4", 4, Side.LEFT, CrewRole.CART_2),
        CrewMember("R4", 4, Side.RIGHT, CrewRole.CART_2),
    )

    const val PURSER = "L1"

    fun member(id: String): CrewMember = members.first { it.id == id }

    val zones: Map<String, CrewZone> = members.associate { it.id to buildZone(it) }

    fun zone(id: String): CrewZone = zones.getValue(id)

    private fun buildZone(c: CrewMember): CrewZone {
        val x = A350.exitX
        val n = c.door
        val lo = if (n > 1) (x[n - 2] + x[n - 1]) / 2 else -2.0
        val hi = if (n < 4) (x[n] + x[n - 1]) / 2 else 60.0
        fun sideOf(y: Double) = if (y < 0) Side.LEFT else Side.RIGHT
        return CrewZone(
            crew = c,
            fromX = lo,
            toX = hi,
            seats = A350.seats.filter { it.x >= lo && it.x < hi && it.side == c.side },
            bins = A350.bins.filter { (it.x0 + it.x1) / 2 in lo..<hi && sideOf(it.y) == c.side },
            lavatories = A350.lavatories.filter { it.door == n && it.side == c.side },
        )
    }

    /** Who should go: the crew member who works the nearest door on that aisle side. */
    fun forPosition(x: Double, y: Double): CrewMember =
        member("${if (y < 0) 'L' else 'R'}${A350.nearestDoorNumber(x)}")

    fun forSeat(seat: SeatId): CrewMember = A350.seat(seat).let { forPosition(it.x, it.y) }

    fun forLavatory(id: Char): CrewMember = A350.lavatory(id).let { forPosition(it.x, it.y) }

    fun forZone(zone: CabinZone): CrewMember = forPosition((zone.x0 + zone.x1) / 2, -1.0)

    /** The other crew member at the same door. */
    fun partner(id: String): String = "${if (id[0] == 'L') 'R' else 'L'}${id[1]}"

    /** Safety equipment each station checks before departure. */
    fun equipment(id: String): List<Equipment> = buildList {
        addAll(listOf(Equipment.OXYGEN_BOTTLE, Equipment.FIRE_EXTINGUISHER, Equipment.SMOKE_HOOD, Equipment.FLASHLIGHT, Equipment.DEMO_LIFE_VEST))
        when (id) {
            "L1" -> addAll(listOf(Equipment.FIRST_AID_KIT, Equipment.DEFIBRILLATOR, Equipment.MEGAPHONE))
            "R2" -> add(Equipment.MEGAPHONE)
            "L3" -> add(Equipment.FIRST_AID_KIT)
            "L4" -> addAll(listOf(Equipment.FIRST_AID_KIT, Equipment.MEGAPHONE))
        }
    }
}

enum class Equipment { OXYGEN_BOTTLE, FIRE_EXTINGUISHER, SMOKE_HOOD, FLASHLIGHT, DEMO_LIFE_VEST, FIRST_AID_KIT, DEFIBRILLATOR, MEGAPHONE }
