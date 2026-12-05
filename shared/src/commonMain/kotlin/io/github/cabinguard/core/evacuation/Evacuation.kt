package io.github.cabinguard.core.evacuation

import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.Door
import io.github.cabinguard.core.cabin.SeatId
import io.github.cabinguard.core.util.stableHash
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sign

/** Passengers who need help to leave (special service request codes). */
enum class Assist(val speedFactor: Double, val extraDelayS: Double, val slowAtDoor: Boolean) {
    WCHC(0.4, 3.0, true), // wheelchair, cannot walk
    WCHS(0.6, 1.0, true), // cannot manage steps or the slide alone
    BLND(0.7, 1.0, false), // blind or low vision
    DEAF(1.0, 1.5, false), // does not hear the commands
    UMNR(1.0, 1.0, false), // child travelling alone
    INF(1.0, 1.0, false), // carries a lap infant
}

/** One person in the evacuation model. Positions are metres in cabin coordinates. */
class Evacuee internal constructor(
    val key: String,
    val seat: SeatId?,
    var x: Double,
    var y: Double,
    /** Walking speed, m/s. */
    val speed: Double,
    /** Reaction time before they start moving, s. */
    val delay: Double,
    /** Time they need at the door and on the slide, s. */
    val gap: Double,
    val assist: Assist?,
) {
    var door: String = ""
        internal set
    var lane: Int = 1
        internal set

    /** 0 seated, 1 stepping into the aisle, 2 walking, 3 queueing at the door, 5 out. */
    var phase: Int = 0
        internal set
    internal var arrivedAtMs: Long = 0
    var outAtMs: Long? = null
        internal set

    val isOut: Boolean get() = phase >= 5

    internal fun copy(): Evacuee = Evacuee(key, seat, x, y, speed, delay, gap, assist)

    internal fun walkTo(d: Door): Double = (abs(y - d.y) + abs(x - d.x)) / speed + delay
}

/** Somebody on board at the moment the evacuation starts. */
data class Occupant(val key: String, val seat: SeatId?, val x: Double, val y: Double, val assist: Assist? = null)

data class SlideFailure(val door: String, val atSeconds: Double)

enum class Scenario(val blocked: Set<String>, val failure: SlideFailure? = null) {
    ALL_DOORS(emptySet()),
    RIGHT_SIDE_FIRE(setOf("R1", "R2", "R3", "R4")),
    L2_R3_BLOCKED(setOf("L2", "R3")),
    RIGHT_FIRE_L2_SLIDE_FAILS(setOf("R1", "R2", "R3", "R4"), SlideFailure("L2", 20.0)),
}

enum class Strategy(val live: Boolean) {
    /** What happens without guidance: everyone heads for the nearest usable door. */
    NEAREST(false),

    /** Doors balanced by expected queue at the start, not changed afterwards. */
    BALANCED(false),

    /** CabinGuard: balanced at the start and re-balanced every 2 s, at once when a slide fails. */
    LIVE(true),
}

data class DoorResult(val door: String, val people: Int, val lastOutSeconds: Double)

data class EvacResult(
    val strategy: Strategy,
    val seconds: Double,
    val perDoor: List<DoorResult>,
    /** People sent to a door that is not their nearest because the nearest is blocked. */
    val rerouted: Int,
    /** Re-assignments made while people were already moving. */
    val liveMoves: Int,
    val everyoneOut: Boolean,
)

data class EvacPlan(val scenario: Scenario, val people: Int, val results: List<EvacResult>) {
    fun of(s: Strategy): EvacResult = results.first { it.strategy == s }
    val ours: EvacResult get() = of(Strategy.LIVE)
    val savedVsNearest: Double get() = of(Strategy.NEAREST).seconds - ours.seconds
}

/**
 * Door assignment and a step-by-step queue simulation of an evacuation.
 * Port of the web preview's model; the same numbers come out on every platform.
 */
object Evacuation {
    /** Seconds per person through a door with a slide (demo value). */
    const val FLOW_S = 1.05
    const val CERTIFICATION_TARGET_S = 90.0
    internal const val QUEUE_GAP_M = 0.48

    fun people(occupants: List<Occupant>): List<Evacuee> = occupants.map { o ->
        val h = stableHash(o.key)
        val a = o.assist
        Evacuee(
            key = o.key,
            seat = o.seat,
            x = o.x,
            y = o.y,
            speed = 1.25 * (a?.speedFactor ?: 1.0) * (0.9 + ((h ushr 10) % 1000) / 1000.0 * 0.2),
            delay = 1.2 + (h % 1000) / 1000.0 * 2.8 + (a?.extraDelayS ?: 0.0),
            gap = if (a?.slowAtDoor == true) 3.2 else FLOW_S,
            assist = a,
        )
    }

    /** Returns the number of people rerouted away from a blocked nearest door. */
    fun assignDoors(people: List<Evacuee>, blocked: Set<String>, strategy: Strategy): Int {
        val doors = A350.doors
        val usable = doors.filter { it.id !in blocked }
        require(usable.isNotEmpty()) { "At least one door must be usable" }
        val load = doors.associate { it.id to 0 }.toMutableMap()
        fun near(p: Evacuee) = doors.minBy { p.walkTo(it) }
        var rerouted = 0
        for (p in people.sortedBy { it.walkTo(near(it)) }) {
            val best = if (strategy == Strategy.NEAREST) {
                usable.minBy { p.walkTo(it) }
            } else {
                usable.minBy { maxOf(p.walkTo(it), load.getValue(it.id) * FLOW_S) + p.gap }
            }
            p.door = best.id
            load[best.id] = load.getValue(best.id) + 1
            if (near(p).id in blocked) rerouted++
            p.lane = if (abs(p.y) > 0.3) sign(p.y).toInt() else best.side.sign
        }
        return rerouted
    }

    /** Plans one scenario: the same people under each strategy. */
    fun plan(occupants: List<Occupant>, scenario: Scenario): EvacPlan {
        val results = Strategy.entries.map { st ->
            val ppl = people(occupants)
            val rerouted = assignDoors(ppl, scenario.blocked, st)
            val run = EvacuationRun(ppl, scenario, live = st.live, startMs = 0)
            var now = 0L
            while (now < 400_000 && !run.step(now + 500)) now += 500
            run.result(st, rerouted)
        }
        return EvacPlan(scenario, occupants.size, results)
    }
}

/**
 * A running evacuation. Call [step] with the current time; the same object drives the live view in the app and
 * the what-if comparison in [Evacuation.plan].
 */
class EvacuationRun(val people: List<Evacuee>, val scenario: Scenario, val live: Boolean, val startMs: Long) {
    val blocked: MutableSet<String> = scenario.blocked.toMutableSet()
    val count: MutableMap<String, Int> = A350.doors.associate { it.id to 0 }.toMutableMap()
    private val next = A350.doors.associate { it.id to 0L }.toMutableMap()

    /** When each slide is ready (inflation takes about 5-7 s); `null` for a blocked door. */
    private val open: MutableMap<String, Long?> = A350.doors.associate { d ->
        d.id to if (d.id in blocked) null else startMs + ((5 + (stableHash("door${d.id}") % 1000) / 1000.0 * 2.2) * 1000).toLong()
    }.toMutableMap()

    var liveMoves: Int = 0
        private set
    var failedAtMs: Long? = null
        private set
    var movedAtFailure: Int = 0
        private set
    private var redirectAtMs: Long? = null
    private var lastLiveMs = startMs
    var lastOutMs: Long? = null
        private set
    private var lastMs = startMs

    val outCount: Int get() = people.count { it.isOut }
    val done: Boolean get() = people.all { it.isOut }

    fun elapsedSeconds(nowMs: Long): Double = (nowMs - startMs) / 1000.0

    fun slideReady(door: String, nowMs: Long): Boolean = open[door]?.let { nowMs >= it } ?: false

    private fun liveReassign(force: Boolean): Int {
        val usable = A350.doors.filter { it.id !in blocked }
        val remaining = usable.associate { it.id to 0 }.toMutableMap()
        for (p in people) if (!p.isOut && remaining.containsKey(p.door)) remaining[p.door] = remaining.getValue(p.door) + 1
        var moved = 0
        for (p in people) {
            val blockedNow = p.door in blocked
            if (p.isOut || (p.phase >= 3 && !blockedNow)) continue
            fun est(d: Door): Double = maxOf(
                (abs(p.y - d.y) + abs(p.x - d.x)) / p.speed,
                ((remaining[d.id] ?: 0) - if (p.door == d.id) 1 else 0) * Evacuation.FLOW_S,
            )
            val best = usable.minByOrNull { est(it) } ?: continue
            val bt = est(best)
            if (blockedNow || (!force && est(A350.door(p.door)) - bt > 4)) {
                if (!blockedNow) remaining[p.door] = (remaining[p.door] ?: 1) - 1
                remaining[best.id] = remaining.getValue(best.id) + 1
                p.door = best.id
                moved++
                if (p.phase >= 3) p.phase = 2
            }
        }
        liveMoves += moved
        return moved
    }

    /** Advances the model to [nowMs]. Returns true when everyone is out. */
    fun step(nowMs: Long): Boolean {
        val dt = ((nowMs - lastMs) / 1000.0).coerceIn(0.0, 1.0)
        lastMs = nowMs
        val t = (nowMs - startMs) / 1000.0
        val f = scenario.failure
        if (f != null && failedAtMs == null && t >= f.atSeconds) {
            failedAtMs = nowMs
            blocked += f.door
            open[f.door] = null
            if (live) movedAtFailure = liveReassign(force = true) else redirectAtMs = nowMs + 8_000 // crew notice and shout
        }
        val r = redirectAtMs
        if (r != null && nowMs >= r) {
            redirectAtMs = null
            val usable = A350.doors.filter { it.id !in blocked }
            for (p in people) if (!p.isOut && p.door in blocked) {
                p.door = usable.minBy { (abs(p.y - it.y) + abs(p.x - it.x)) / p.speed }.id
                if (p.phase >= 3) p.phase = 2
            }
        }
        if (live && nowMs - lastLiveMs >= 2_000) {
            lastLiveMs = nowMs
            liveReassign(force = false)
        }
        val lanes = mutableMapOf<Pair<Int, Int>, MutableList<Evacuee>>()
        for (p in people) {
            when (p.phase) {
                0 -> if (t >= p.delay) p.phase = 1
                1 -> {
                    val ly = p.lane * A350.aisleY(p.x)
                    p.y += sign(ly - p.y) * min(abs(ly - p.y), p.speed * 0.8 * dt)
                    if (abs(ly - p.y) < 0.02) p.phase = 2
                }
                2 -> {
                    val d = A350.door(p.door)
                    val dir = sign(d.x - p.x).toInt().let { if (it == 0) 1 else it }
                    lanes.getOrPut(p.lane to dir) { mutableListOf() } += p
                }
            }
        }
        for ((key, list) in lanes) {
            val dir = key.second
            list.sortByDescending { dir * it.x }
            var limit: Double? = null
            for (p in list) {
                val d = A350.door(p.door)
                val want = p.x + dir * min(abs(d.x - p.x), p.speed * dt)
                val lim = limit
                p.x = when {
                    lim == null -> want
                    dir > 0 -> min(want, lim - Evacuation.QUEUE_GAP_M)
                    else -> maxOf(want, lim + Evacuation.QUEUE_GAP_M)
                }
                p.y = p.lane * A350.aisleY(p.x)
                limit = p.x
                if (abs(d.x - p.x) < 0.05) {
                    p.phase = 3
                    p.arrivedAtMs = nowMs
                }
            }
        }
        for (d in A350.doors) {
            val queue = people.filter { it.door == d.id && it.phase in 3..4 }.sortedBy { it.arrivedAtMs }
            if (queue.isEmpty()) continue
            var k = 0
            while (k < queue.size) {
                val opensAt = open[d.id] ?: break
                if (nowMs < maxOf(next.getValue(d.id), opensAt) || hypot(queue[k].x - d.x, queue[k].y - d.y) >= 0.5) break
                val p = queue[k++]
                p.phase = 5
                p.outAtMs = nowMs
                next[d.id] = maxOf(next.getValue(d.id), opensAt) + (p.gap * 1000).toLong()
                count[d.id] = count.getValue(d.id) + 1
                lastOutMs = nowMs
            }
            queue.drop(k).forEachIndexed { i, p ->
                val ty = d.y - d.side.sign * min(2.2, i * 0.36)
                val tx = d.x + if (i > 5) (i - 5) * 0.3 * (if (d.number == 4) -1 else 1) else 0.0
                p.y += sign(ty - p.y) * min(abs(ty - p.y), p.speed * dt)
                p.x += sign(tx - p.x) * min(abs(tx - p.x), p.speed * dt)
            }
        }
        return done
    }

    fun result(strategy: Strategy, rerouted: Int): EvacResult {
        val per = A350.doors.map { d ->
            DoorResult(d.id, count.getValue(d.id), people.filter { it.door == d.id }.mapNotNull { it.outAtMs }.maxOrNull()?.let { (it - startMs) / 1000.0 } ?: 0.0)
        }
        val endMs = lastOutMs ?: lastMs
        return EvacResult(strategy, (endMs - startMs) / 1000.0 + 3, per, rerouted, liveMoves, done)
    }
}
