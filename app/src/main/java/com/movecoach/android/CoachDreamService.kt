package com.movecoach.android

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.service.dreams.DreamService

/**
 * Interactive Android Screensaver (DreamService) reusing [CoachView] while docked/charging.
 */
class CoachDreamService : DreamService(), SensorEventListener {

    private var coachView: CoachView? = null
    private var sensorManager: SensorManager? = null
    private var proximitySensor: Sensor? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = true

        val view = CoachView(this)
        coachView = view
        setContentView(view)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        proximitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        coachView?.startLoop()
        proximitySensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onDreamingStopped() {
        sensorManager?.unregisterListener(this)
        coachView?.stopLoop()
        super.onDreamingStopped()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_PROXIMITY) {
            val dist = event.values.firstOrNull() ?: return
            coachView?.onProximitySample(dist, event.sensor.maximumRange)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
