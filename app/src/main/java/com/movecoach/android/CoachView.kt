package com.movecoach.android

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import com.movecoach.core.AudioCue
import com.movecoach.core.CoachConfig
import com.movecoach.core.ProximityGestureDetector
import com.movecoach.core.SessionPhase
import com.movecoach.core.SessionStateMachine
import com.movecoach.render.CoachRenderer
import com.movecoach.render.HitAction
import com.movecoach.render.Palette
import com.movecoach.render.Palettes
import com.movecoach.render.PixelBuffer
import java.util.Calendar
import java.util.Locale

/**
 * Custom portrait pixel-art View rendering an adaptive `180 x virtualH` (`320..400`)
 * [PixelBuffer] with nearest-neighbor integer scaling and virtual-space touch routing.
 */
class CoachView(context: Context) : View(context) {

    private val store = CoachStore(context)
    private val renderer = CoachRenderer()
    private val waveDetector = ProximityGestureDetector()
    private val calendar = Calendar.getInstance()

    val stateMachine: SessionStateMachine = SessionStateMachine(
        initialConfig = store.loadConfig(),
        initialLog = store.loadLog()
    )

    var onConfigChanged: ((CoachConfig) -> Unit)? = null

    private var config: CoachConfig = stateMachine.config
    private var palette: Palette = Palettes.byId(config.paletteId)
    private var settingsOpen: Boolean = false
    private var running: Boolean = false

    private var virtualW: Int = CoachRenderer.VIRTUAL_WIDTH
    private var virtualH: Int = CoachRenderer.MIN_VIRTUAL_HEIGHT
    private var scale: Int = 1
    private var pixelBuffer: PixelBuffer = PixelBuffer(virtualW, virtualH)
    private var virtualBitmap: Bitmap = Bitmap.createBitmap(virtualW, virtualH, Bitmap.Config.ARGB_8888)

    private val blitPaint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
        isDither = false
    }
    private val srcRect = Rect(0, 0, virtualW, virtualH)
    private val dstRect = Rect()

    private var lastFrameMs: Long = SystemClock.elapsedRealtime()
    private var animTimeSec: Float = 0f

    // Subtle bounded orbit for OLED burn-in mitigation during IDLE
    private val burnInOrbit = arrayOf(
        0 to 0, 2 to 0, 2 to 2, 0 to 2,
        -2 to 2, -2 to 0, -2 to -2, 0 to -2
    )

    private val frameRunnable = Runnable {
        if (!running) return@Runnable
        invalidate()
    }

    init {
        stateMachine.onAudioCue = { cue: AudioCue ->
            if (config.chimeEnabled) {
                AudioCues.play(context, cue)
            }
        }
        stateMachine.onLogChanged = { updatedLog ->
            store.saveLog(updatedLog)
        }
    }

    fun startLoop() {
        if (running) return
        running = true
        lastFrameMs = SystemClock.elapsedRealtime()
        waveDetector.reset()
        invalidate()
    }

    fun stopLoop() {
        running = false
        removeCallbacks(frameRunnable)
    }

    fun onProximitySample(distanceCm: Float, maxRangeCm: Float) {
        if (!config.proximityGestureEnabled) return
        val nowMs = SystemClock.elapsedRealtime()
        if (waveDetector.onSample(distanceCm, maxRangeCm, nowMs)) {
            val (dayKey, minuteOfDay) = readWallClock()
            if (stateMachine.onProximityWave(System.currentTimeMillis(), dayKey, minuteOfDay)) {
                invalidate()
            }
        }
    }

    fun currentConfig(): CoachConfig = config

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        val newScale = maxOf(1, minOf(w / CoachRenderer.VIRTUAL_WIDTH, h / CoachRenderer.MIN_VIRTUAL_HEIGHT))
        val newVirtualH = (h / newScale).coerceIn(
            CoachRenderer.MIN_VIRTUAL_HEIGHT,
            CoachRenderer.MAX_VIRTUAL_HEIGHT
        )
        scale = newScale
        virtualW = CoachRenderer.VIRTUAL_WIDTH
        virtualH = newVirtualH
        pixelBuffer = PixelBuffer(virtualW, virtualH)
        virtualBitmap = Bitmap.createBitmap(virtualW, virtualH, Bitmap.Config.ARGB_8888)
        srcRect.set(0, 0, virtualW, virtualH)
        val drawW = virtualW * scale
        val drawH = virtualH * scale
        val left = (w - drawW) / 2
        val top = (h - drawH) / 2
        dstRect.set(left, top, left + drawW, top + drawH)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)

        val nowRealMs = SystemClock.elapsedRealtime()
        val dtSec = ((nowRealMs - lastFrameMs).coerceIn(0L, 500L)) / 1000f
        lastFrameMs = nowRealMs
        animTimeSec += dtSec

        val nowEpochMs = System.currentTimeMillis()
        val (dayKey, minuteOfDay) = readWallClock(nowEpochMs)
        stateMachine.tick(dtSec, nowEpochMs, dayKey, minuteOfDay)
        val snap = stateMachine.snapshot(nowEpochMs, minuteOfDay)

        val clockText = String.format(Locale.US, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60)
        renderer.render(
            buf = pixelBuffer,
            snap = snap,
            config = config,
            palette = palette,
            clockText = clockText,
            animTimeSec = animTimeSec,
            dtSec = dtSec,
            settingsOpen = settingsOpen
        )

        virtualBitmap.setPixels(pixelBuffer.pixels, 0, virtualW, 0, 0, virtualW, virtualH)

        var ox = 0
        var oy = 0
        if (snap.phase == SessionPhase.IDLE && !settingsOpen) {
            val stepIdx = ((nowEpochMs / 60_000L) % burnInOrbit.size).toInt()
            ox = burnInOrbit[stepIdx].first
            oy = burnInOrbit[stepIdx].second
        }

        val shiftedDst = Rect(dstRect.left + ox, dstRect.top + oy, dstRect.right + ox, dstRect.bottom + oy)
        canvas.drawBitmap(virtualBitmap, srcRect, shiftedDst, blitPaint)

        if (running) {
            val delayMs = if (snap.phase == SessionPhase.IDLE && !settingsOpen) 250L else 42L
            postDelayed(frameRunnable, delayMs)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        if (scale <= 0) return true
        val vx = ((event.x - dstRect.left) / scale).toInt()
        val vy = ((event.y - dstRect.top) / scale).toInt()
        val action = renderer.hitTest(vx, vy) ?: return true
        handleAction(action)
        invalidate()
        return true
    }

    private fun handleAction(action: HitAction) {
        val nowEpochMs = System.currentTimeMillis()
        val (dayKey, minuteOfDay) = readWallClock(nowEpochMs)
        when (action) {
            HitAction.MOVE_NOW -> stateMachine.moveNow(nowEpochMs, dayKey, minuteOfDay)
            HitAction.OPEN_SETTINGS -> settingsOpen = true
            HitAction.CLOSE_SETTINGS -> settingsOpen = false
            HitAction.START -> stateMachine.start()
            HitAction.SWAP -> stateMachine.swap()
            HitAction.SNOOZE -> stateMachine.snooze(10, nowEpochMs)
            HitAction.PAUSE_RESUME -> stateMachine.togglePause()
            HitAction.DONE -> stateMachine.done(nowEpochMs, dayKey, minuteOfDay)
            HitAction.DISMISS_COMPLETE -> stateMachine.done(nowEpochMs, dayKey, minuteOfDay)
            HitAction.SET_INTERVAL -> applyConfig(config.nextInterval(), nowEpochMs, minuteOfDay)
            HitAction.SET_WINDOW -> applyConfig(config.copy(activeWindow = config.activeWindow.next()), nowEpochMs, minuteOfDay)
            HitAction.SET_POSTURE -> applyConfig(config.copy(postureFilter = config.postureFilter.next()), nowEpochMs, minuteOfDay)
            HitAction.SET_MODALITY -> applyConfig(config.copy(modalityFilter = config.modalityFilter.next()), nowEpochMs, minuteOfDay)
            HitAction.SET_THEME -> {
                val nextPal = Palettes.next(palette)
                applyConfig(config.copy(paletteId = nextPal.id), nowEpochMs, minuteOfDay)
            }
            HitAction.SET_CHIME -> applyConfig(config.copy(chimeEnabled = !config.chimeEnabled), nowEpochMs, minuteOfDay)
            HitAction.SET_WAVE -> applyConfig(config.copy(proximityGestureEnabled = !config.proximityGestureEnabled), nowEpochMs, minuteOfDay)
            HitAction.SET_AUTODIM -> applyConfig(config.copy(autoDimEnabled = !config.autoDimEnabled), nowEpochMs, minuteOfDay)
            HitAction.TEST_ALERT -> {
                settingsOpen = false
                stateMachine.triggerAlertPreview(nowEpochMs, dayKey, minuteOfDay)
            }
        }
    }

    private fun applyConfig(newConfig: CoachConfig, nowEpochMs: Long, minuteOfDay: Int) {
        config = newConfig
        palette = Palettes.byId(newConfig.paletteId)
        store.saveConfig(newConfig)
        stateMachine.updateConfig(newConfig, nowEpochMs, minuteOfDay)
        if (!newConfig.proximityGestureEnabled) {
            waveDetector.reset()
        }
        onConfigChanged?.invoke(newConfig)
    }

    private fun readWallClock(epochMs: Long = System.currentTimeMillis()): Pair<Int, Int> {
        calendar.timeInMillis = epochMs
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val dayKey = year * 10000 + month * 100 + day
        val minuteOfDay = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        return dayKey to minuteOfDay
    }
}
