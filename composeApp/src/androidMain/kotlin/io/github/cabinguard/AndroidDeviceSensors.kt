package io.github.cabinguard

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import io.github.cabinguard.platform.DeviceReading
import io.github.cabinguard.platform.DeviceSensors
import io.github.cabinguard.core.sensing.ThermalState
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Reads the phone's own battery temperature, thermal status and accelerometer.
 *
 * The accelerometer is sampled continuously, but only the peak deviation from 1 g in each second is reported:
 * one small number per second instead of a raw motion stream.
 */
class AndroidDeviceSensors(context: Context) : DeviceSensors {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val handler = Handler(Looper.getMainLooper())
    private var motionListener: SensorEventListener? = null
    private var ticker: Runnable? = null
    private var peakDeviationG = 0.0
    private var hasMotionSample = false

    override val platformName: String = "Android ${Build.VERSION.RELEASE}"

    override fun start(onReading: (DeviceReading) -> Unit) {
        stop()
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer != null) {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0].toDouble()
                    val y = event.values[1].toDouble()
                    val z = event.values[2].toDouble()
                    val magnitudeG = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                    val deviation = abs(magnitudeG - 1.0)
                    if (deviation > peakDeviationG) peakDeviationG = deviation
                    hasMotionSample = true
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME, handler)
            motionListener = listener
        }
        val tick = object : Runnable {
            override fun run() {
                onReading(readNow())
                handler.postDelayed(this, READING_INTERVAL_MS)
            }
        }
        ticker = tick
        handler.postDelayed(tick, READING_INTERVAL_MS)
    }

    override fun stop() {
        motionListener?.let { sensorManager.unregisterListener(it) }
        motionListener = null
        ticker?.let { handler.removeCallbacks(it) }
        ticker = null
        peakDeviationG = 0.0
        hasMotionSample = false
    }

    private fun readNow(): DeviceReading {
        // ACTION_BATTERY_CHANGED is sticky: passing a null receiver just returns the latest value.
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val battery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(null, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            appContext.registerReceiver(null, filter)
        }
        val tenthsOfDegree = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val motion = if (hasMotionSample) peakDeviationG else null
        peakDeviationG = 0.0
        hasMotionSample = false
        return DeviceReading(
            batteryTemperatureC = if (tenthsOfDegree == Int.MIN_VALUE) null else tenthsOfDegree / 10.0,
            thermalState = thermalState(),
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
            motionPeakG = motion,
        )
    }

    private fun thermalState(): ThermalState? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return when (powerManager.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE, PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.NOMINAL
            PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.FAIR
            PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SERIOUS
            else -> ThermalState.CRITICAL
        }
    }

    private companion object {
        const val READING_INTERVAL_MS = 1_000L
    }
}
