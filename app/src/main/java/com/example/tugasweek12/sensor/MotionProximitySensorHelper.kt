package com.example.tugasweek12.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.sqrt

data class MotionState(
    val x: Float,
    val y: Float,
    val z: Float,
    val linearDelta: Float,
    val statusLabel: String,
    val isMoving: Boolean,
    val isFallback: Boolean
)

data class ProximityState(
    val distanceCm: Float,
    val isNear: Boolean,
    val statusLabel: String,
    val isFallback: Boolean
)

class MotionProximitySensorHelper(
    context: Context,
    private val onMotionChanged: (MotionState) -> Unit,
    private val onProximityChanged: (ProximityState) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val proximitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    val isAccelerometerAvailable: Boolean = accelerometerSensor != null
    val isProximityAvailable: Boolean = proximitySensor != null

    var currentMotion: MotionState = MotionState(
        x = 0f,
        y = 0f,
        z = SensorManager.GRAVITY_EARTH,
        linearDelta = 0f,
        statusLabel = "Diam / Stasioner",
        isMoving = false,
        isFallback = !isAccelerometerAvailable
    )
        private set

    var currentProximity: ProximityState = ProximityState(
        distanceCm = 5f,
        isNear = false,
        statusLabel = "Terbuka / Siap Pakai",
        isFallback = !isProximityAvailable
    )
        private set

    fun register() {
        if (accelerometerSensor != null) {
            sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            currentMotion = currentMotion.copy(isFallback = true)
            onMotionChanged(currentMotion)
        }

        if (proximitySensor != null) {
            sensorManager.registerListener(this, proximitySensor, SensorManager.SENSOR_DELAY_NORMAL)
        } else {
            currentProximity = currentProximity.copy(isFallback = true)
            onProximityChanged(currentProximity)
        }
    }

    fun unregister() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        when (event?.sensor?.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val totalMag = sqrt(x * x + y * y + z * z)
                val delta = abs(totalMag - SensorManager.GRAVITY_EARTH)
                val moving = delta > 1.2f
                val label = if (moving) "Sedang Bergerak / Berjalan" else "Diam / Stasioner"

                currentMotion = MotionState(
                    x = x,
                    y = y,
                    z = z,
                    linearDelta = delta,
                    statusLabel = label,
                    isMoving = moving,
                    isFallback = false
                )
                onMotionChanged(currentMotion)
            }

            Sensor.TYPE_PROXIMITY -> {
                val dist = event.values[0]
                val maxRange = proximitySensor?.maximumRange ?: 5f
                val near = dist < maxRange && dist < 5f
                val label = if (near) "Dekat / Tertutup (Mode Saku)" else "Terbuka / Siap Pakai"

                currentProximity = ProximityState(
                    distanceCm = dist,
                    isNear = near,
                    statusLabel = label,
                    isFallback = false
                )
                onProximityChanged(currentProximity)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for motion/proximity status classification
    }
}
