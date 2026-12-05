package io.github.cabinguard.core.sensing

import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.cabin.A350
import io.github.cabinguard.core.cabin.CabinZone
import io.github.cabinguard.core.cabin.SeatId

/** Coarse thermal state, as reported by platforms that do not expose battery temperature (iOS). */
enum class ThermalState { NOMINAL, FAIR, SERIOUS, CRITICAL }

/**
 * Thresholds for battery overheating. Demo values chosen to make the behaviour visible; configurable, not certified.
 */
data class ThermalThresholds(
    val cautionTempC: Double = 45.0,
    val warningTempC: Double = 55.0,
    /** A fast rise is suspicious even below [cautionTempC], once the battery is already warm. */
    val cautionRiseCPerMin: Double = 2.0,
    val cautionRiseMinTempC: Double = 38.0,
    val warningRiseCPerMin: Double = 6.0,
    val warningRiseMinTempC: Double = 45.0,
    val windowMs: Long = 60_000,
    /** The trend needs this many readings over at least [minSpanForTrendMs], so sensor noise cannot fake a rise. */
    val minSamplesForTrend: Int = 4,
    val minSpanForTrendMs: Long = 20_000,
)

enum class ThermalReason { CRITICAL_STATE, SERIOUS_STATE, HOT, RISING }

data class ThermalAssessment(val level: Severity?, val temperatureC: Double?, val risePerMinute: Double?, val reason: ThermalReason?)

/**
 * Detects overheating batteries from temperature, temperature trend and the platform's own thermal state.
 * The trend is a least-squares slope over the recent readings of each seat, so one noisy reading cannot raise an alert.
 */
class ThermalTrendRule(private val t: ThermalThresholds = ThermalThresholds()) {
    private data class Sample(val atMs: Long, val c: Double)

    private val history = mutableMapOf<SeatId, ArrayDeque<Sample>>()

    fun record(seat: SeatId, atMs: Long, temperatureC: Double?, state: ThermalState? = null): ThermalAssessment {
        if (temperatureC != null) {
            val q = history.getOrPut(seat) { ArrayDeque() }
            q.addLast(Sample(atMs, temperatureC))
            while (atMs - q.first().atMs > t.windowMs) q.removeFirst()
        }
        return assess(seat, temperatureC, state)
    }

    fun forget(seat: SeatId) {
        history.remove(seat)
    }

    /** °C per minute, or `null` when there is not enough data. */
    fun risePerMinute(seat: SeatId): Double? {
        val q = history[seat] ?: return null
        if (q.size < t.minSamplesForTrend || q.last().atMs - q.first().atMs < t.minSpanForTrendMs) return null
        val mt = q.sumOf { it.atMs.toDouble() } / q.size
        val mc = q.sumOf { it.c } / q.size
        var cov = 0.0
        var v = 0.0
        for (s in q) {
            val dt = s.atMs - mt
            cov += dt * (s.c - mc)
            v += dt * dt
        }
        return if (v == 0.0) null else cov / v * 60_000.0
    }

    private fun assess(seat: SeatId, c: Double?, state: ThermalState?): ThermalAssessment {
        val rise = risePerMinute(seat)
        val (level, reason) = when {
            state == ThermalState.CRITICAL -> Severity.WARNING to ThermalReason.CRITICAL_STATE
            c != null && c >= t.warningTempC -> Severity.WARNING to ThermalReason.HOT
            c != null && rise != null && rise >= t.warningRiseCPerMin && c >= t.warningRiseMinTempC -> Severity.WARNING to ThermalReason.RISING
            state == ThermalState.SERIOUS -> Severity.CAUTION to ThermalReason.SERIOUS_STATE
            c != null && c >= t.cautionTempC -> Severity.CAUTION to ThermalReason.HOT
            c != null && rise != null && rise >= t.cautionRiseCPerMin && c >= t.cautionRiseMinTempC -> Severity.CAUTION to ThermalReason.RISING
            else -> null to null
        }
        return ThermalAssessment(level, c, rise, reason)
    }
}

enum class TurbulenceLevel { NONE, LIGHT, MODERATE, SEVERE }

data class TurbulenceThresholds(
    val lightG: Double = 0.05,
    val moderateG: Double = 0.2,
    val severeG: Double = 0.5,
    val windowMs: Long = 3_000,
    val staleAfterMs: Long = 5_000,
    /** A zone needs this many reporting phones before it can report turbulence at all. */
    val minReportersPerZone: Int = 3,
    /** Share of reporting phones that must agree: one passenger waving a phone around is not turbulence. */
    val consensusFraction: Double = 0.5,
)

data class ZoneTurbulence(val level: TurbulenceLevel, val reporters: Int, val peakG: Double)

/** Per-zone turbulence from the motion peaks of many phones, by crowd consensus. */
class TurbulenceConsensus(private val t: TurbulenceThresholds = TurbulenceThresholds()) {
    private data class Peak(val atMs: Long, val g: Double)

    private val samples = mutableMapOf<SeatId, ArrayDeque<Peak>>()

    fun record(seat: SeatId, atMs: Long, peakDeviationG: Double) {
        val q = samples.getOrPut(seat) { ArrayDeque() }
        q.addLast(Peak(atMs, peakDeviationG))
        while (atMs - q.first().atMs > t.windowMs) q.removeFirst()
    }

    fun forget(seat: SeatId) {
        samples.remove(seat)
    }

    fun levelFor(g: Double): TurbulenceLevel = when {
        g >= t.severeG -> TurbulenceLevel.SEVERE
        g >= t.moderateG -> TurbulenceLevel.MODERATE
        g >= t.lightG -> TurbulenceLevel.LIGHT
        else -> TurbulenceLevel.NONE
    }

    private fun seatPeak(seat: SeatId, nowMs: Long): Double? {
        val q = samples[seat] ?: return null
        val last = q.lastOrNull() ?: return null
        if (nowMs - last.atMs > t.staleAfterMs) return null
        return q.filter { nowMs - it.atMs <= t.windowMs }.maxOfOrNull { it.g } ?: last.g
    }

    fun zone(zone: CabinZone, nowMs: Long): ZoneTurbulence {
        val peaks = samples.keys.filter { A350.seatOrNull(it) != null && A350.zoneOf(it) == zone }.mapNotNull { seatPeak(it, nowMs) }
        val n = peaks.size
        if (n < t.minReportersPerZone) return ZoneTurbulence(TurbulenceLevel.NONE, n, 0.0)
        val levels = peaks.map { levelFor(it) }
        val agreed = listOf(TurbulenceLevel.SEVERE, TurbulenceLevel.MODERATE, TurbulenceLevel.LIGHT)
            .firstOrNull { lv -> levels.count { it >= lv }.toDouble() / n >= t.consensusFraction }
        val sorted = peaks.sorted()
        return ZoneTurbulence(agreed ?: TurbulenceLevel.NONE, n, sorted[sorted.size / 2])
    }

    fun all(nowMs: Long): Map<CabinZone, ZoneTurbulence> = CabinZone.entries.associateWith { zone(it, nowMs) }
}

/** What the passenger is doing, inferred from seat signals only. No cameras, no microphones. */
enum class Activity { WATCHING, SLEEPING, READING, EATING, LAPTOP, PHONE, RESTING, AWAY }

enum class Screen { OFF, MAP, FILM, SERIES, GAME }

data class SeatSignals(
    val occupied: Boolean,
    val trayDown: Boolean = false,
    val mealOnTray: Boolean = false,
    /** Power drawn from the seat socket, watts. */
    val socketWatts: Double = 0.0,
    /** How long the seat pan has moved only at breathing level. */
    val stillMs: Long = 0,
    val readingLight: Boolean = false,
    val screen: Screen = Screen.OFF,
    /** 0 = upright, 1 = fully reclined or flat. */
    val recline: Double = 0.0,
    val phoneActive: Boolean = false,
)

object ActivityInference {
    /** Seat-pan movement at breathing level for this long counts as asleep. */
    const val STILL_MS: Long = 8_000

    fun infer(s: SeatSignals): Activity = when {
        !s.occupied -> Activity.AWAY
        s.trayDown && s.mealOnTray -> Activity.EATING
        s.trayDown && s.socketWatts >= 25 -> Activity.LAPTOP
        s.stillMs >= STILL_MS && !s.readingLight && (s.screen == Screen.OFF || s.recline >= 0.6) -> Activity.SLEEPING
        s.screen == Screen.FILM || s.screen == Screen.SERIES || s.screen == Screen.GAME -> Activity.WATCHING
        s.readingLight -> Activity.READING
        s.phoneActive -> Activity.PHONE
        else -> Activity.RESTING
    }
}
