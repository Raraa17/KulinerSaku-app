package com.example.tugasweek12.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class LightSensorHelper(context: Context, private val onLightChanged: (Float, String) -> Unit) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
    var currentLux: Float = 300f
        private set
    var lightCategory: String = "Cahaya Sedang / Teduh"
        private set

    fun register() {
        lightSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun unregister() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            currentLux = event.values[0]
            lightCategory = when {
                currentLux < 50f -> "Redup / Malam / Indoor"
                currentLux <= 500f -> "Cahaya Sedang / Teduh"
                else -> "Terang / Siang / Outdoor"
            }
            onLightChanged(currentLux, lightCategory)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
