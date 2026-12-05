package io.github.cabinguard.core.util

import kotlin.math.abs
import kotlin.math.roundToLong

/** 32-bit FNV-1a hash of a string: a stable "random" number per seat or door, the same on every platform. */
fun stableHash(text: String): Long {
    var h = -2128831035 // 2166136261 as a signed 32-bit int
    for (ch in text) h = (h xor ch.code) * 16777619
    return h.toLong() and 0xFFFFFFFFL
}

/** Fraction in [0, 1) derived from [stableHash]. */
fun stableFraction(text: String, salt: Int = 0): Double = ((stableHash(text) ushr salt) % 1000) / 1000.0

/** `m:ss` for a duration in seconds, never negative. */
fun formatMinSec(seconds: Double): String {
    val s = maxOf(0L, seconds.roundToLong())
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/** Fixed decimals without platform formatting (works the same on JVM, Android and Wasm). */
fun Double.formatDecimals(decimals: Int): String {
    var factor = 1L
    repeat(decimals) { factor *= 10 }
    val scaled = (abs(this) * factor).roundToLong()
    val sign = if (this < 0 && scaled != 0L) "-" else ""
    val whole = scaled / factor
    if (decimals == 0) return "$sign$whole"
    val frac = (scaled % factor).toString().padStart(decimals, '0')
    return "$sign$whole.$frac"
}
