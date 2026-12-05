package io.github.cabinguard.platform

import io.github.cabinguard.core.sensing.ThermalState

/** One reading from the phone the app runs on, about once per second. */
data class DeviceReading(
    val batteryTemperatureC: Double?,
    val thermalState: ThermalState?,
    val isCharging: Boolean,
    /** Peak deviation from 1 g during the last second, or `null` without an accelerometer. */
    val motionPeakG: Double?,
)

/**
 * The only platform-specific part of the app: the phone's own sensors.
 * Android implements it; desktop and web pass `null` and show the simulated cabin only.
 */
interface DeviceSensors {
    val platformName: String

    fun start(onReading: (DeviceReading) -> Unit)

    fun stop()
}
