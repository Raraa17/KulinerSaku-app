package com.example.tugasweek12.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.util.Calendar

class LightSensorHelper(
    context: Context,
    private val onLightChanged: (Float, String) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    val isSensorAvailable: Boolean = lightSensor != null
    var isUsingFallback: Boolean = !isSensorAvailable
        private set

    var currentLux: Float = 250f
        private set
    var lightCategory: String = "Cahaya Sedang"
        private set

    fun register() {
        if (lightSensor != null) {
            isUsingFallback = false
            sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
        } else {
            isUsingFallback = true
            applyFallbackReading()
        }
    }

    fun unregister() {
        if (lightSensor != null) {
            sensorManager.unregisterListener(this)
        }
    }

    private fun applyFallbackReading() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        currentLux = when (hour) {
            in 9..15 -> 820f
            in 6..8, in 16..17 -> 260f
            else -> 32f
        }
        lightCategory = categorizeLux(currentLux)
        onLightChanged(currentLux, lightCategory)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            isUsingFallback = false
            currentLux = event.values[0]
            lightCategory = categorizeLux(currentLux)
            onLightChanged(currentLux, lightCategory)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not required for TYPE_LIGHT lux categorization
    }

    private fun categorizeLux(lux: Float): String {
        return when {
            lux < 50f -> "Redup / Malam / Indoor"
            lux <= 500f -> "Cahaya Sedang"
            else -> "Terang / Siang / Outdoor"
        }
    }
}
