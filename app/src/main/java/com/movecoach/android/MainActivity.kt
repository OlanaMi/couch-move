package com.movecoach.android

import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import com.movecoach.core.AutoDimController

/**
 * Fullscreen always-on portrait desk appliance Activity (`minSdk 21`, zero AndroidX).
 * Connects ambient light auto-dimming and proximity hand-wave gestures to [CoachView].
 */
class MainActivity : Activity(), SensorEventListener {

    private lateinit var coachView: CoachView
    private var sensorManager: SensorManager? = null
    private var lightSensor: Sensor? = null
    private var proximitySensor: Sensor? = null
    private val autoDimController = AutoDimController()
    private var dimRampScheduled = false
    private val uiHandler = Handler(Looper.getMainLooper())

    private val dimRampRunnable = object : Runnable {
        override fun run() {
            dimRampScheduled = false
            if (!coachView.currentConfig().autoDimEnabled) return
            autoDimController.step(SystemClock.elapsedRealtime())?.let { applyWindowBrightness(it) }
            if (!autoDimController.isSettled()) {
                scheduleDimRamp()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        coachView = CoachView(this).apply {
            onConfigChanged = { cfg ->
                if (!cfg.autoDimEnabled) {
                    cancelDimRamp()
                    autoDimController.reset()
                    applyWindowBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
                }
            }
        }
        setContentView(coachView)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        proximitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        enterFullscreen()
    }

    override fun onResume() {
        super.onResume()
        enterFullscreen()
        coachView.startLoop()
        lightSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        proximitySensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        coachView.stopLoop()
        cancelDimRamp()
        sensorManager?.unregisterListener(this)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterFullscreen()
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_LIGHT -> {
                if (!coachView.currentConfig().autoDimEnabled) return
                val lux = event.values.firstOrNull() ?: return
                autoDimController.onLuxSample(lux, SystemClock.elapsedRealtime())?.let {
                    applyWindowBrightness(it)
                }
                if (!autoDimController.isSettled()) {
                    scheduleDimRamp()
                }
            }
            Sensor.TYPE_PROXIMITY -> {
                val dist = event.values.firstOrNull() ?: return
                coachView.onProximitySample(dist, event.sensor.maximumRange)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun scheduleDimRamp() {
        if (dimRampScheduled) return
        dimRampScheduled = true
        uiHandler.postDelayed(dimRampRunnable, 100L)
    }

    private fun cancelDimRamp() {
        dimRampScheduled = false
        uiHandler.removeCallbacks(dimRampRunnable)
    }

    private fun applyWindowBrightness(brightness: Float) {
        val lp = window.attributes
        lp.screenBrightness = brightness
        window.attributes = lp
    }

    @Suppress("DEPRECATION")
    private fun enterFullscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }
}
