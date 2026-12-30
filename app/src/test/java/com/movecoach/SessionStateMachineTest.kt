package com.movecoach

import com.movecoach.core.ActiveWindow
import com.movecoach.core.AudioCue
import com.movecoach.core.CoachConfig
import com.movecoach.core.MoveCatalog
import com.movecoach.core.MoveScheduler
import com.movecoach.core.SessionPhase
import com.movecoach.core.SessionStateMachine
import com.movecoach.core.SubPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStateMachineTest {

    @Test
    fun fullLifecycleIdleAlertActiveCompleteIdle() {
        val cues = mutableListOf<AudioCue>()
        val sm = SessionStateMachine(
            scheduler = MoveScheduler(seed = 77),
            initialConfig = CoachConfig(intervalMinutes = 30, activeWindow = ActiveWindow.W_09_18)
        )
        sm.onAudioCue = { cues.add(it) }

        val t0 = 1_000_000L
        val day = 20261229
        sm.tick(0.1f, t0, day, 10 * 60)
        assertEquals(SessionPhase.IDLE, sm.phase)

        // Quiet hours should NOT trigger alert even past due time
        sm.tick(0.1f, t0 + 31 * 60_000L, day, 20 * 60)
        assertEquals(SessionPhase.IDLE, sm.phase)

        // Active window triggers ALERT + audio cue
        sm.tick(0.1f, t0 + 31 * 60_000L, day, 11 * 60)
        assertEquals(SessionPhase.ALERT, sm.phase)
        assertEquals(listOf(AudioCue.ALERT), cues)
        val firstMoveId = sm.currentMove!!.id

        // Swap picks a different move
        assertTrue(sm.swap())
        assertNotEquals(firstMoveId, sm.currentMove!!.id)

        // Start enters ACTIVE
        assertTrue(sm.start())
        assertEquals(SessionPhase.ACTIVE, sm.phase)
        assertEquals(AudioCue.START, cues.last())

        // Pause freezes progress
        assertTrue(sm.togglePause())
        sm.tick(0.5f, t0 + 32 * 60_000L, day, 11 * 60)
        assertEquals(0f, sm.snapshot().activeProgress!!.elapsedSec, 0.001f)
        assertTrue(sm.togglePause())

        // Complete via done()
        assertTrue(sm.done(t0 + 32 * 60_000L, day, 11 * 60))
        assertEquals(SessionPhase.COMPLETE, sm.phase)
        assertEquals(AudioCue.COMPLETE, cues.last())
        assertEquals(1, sm.log.totalCompleted)

        // Complete banner auto-returns to IDLE after 3.5s
        var elapsed = 0f
        while (elapsed < 4.0f) {
            sm.tick(0.5f, t0 + 32 * 60_000L + (elapsed * 1000).toLong(), day, 11 * 60)
            elapsed += 0.5f
        }
        assertEquals(SessionPhase.IDLE, sm.phase)
    }

    @Test
    fun snoozePostponesAlertByRequestedMinutes() {
        val sm = SessionStateMachine(initialConfig = CoachConfig(intervalMinutes = 20))
        val t0 = 5_000_000L
        sm.triggerAlertPreview(t0, 20261229, 10 * 60)
        assertEquals(SessionPhase.ALERT, sm.phase)

        assertTrue(sm.snooze(10, t0))
        assertEquals(SessionPhase.IDLE, sm.phase)

        sm.tick(0.1f, t0 + 9 * 60_000L, 20261229, 10 * 60 + 9)
        assertEquals(SessionPhase.IDLE, sm.phase)

        sm.tick(0.1f, t0 + 10 * 60_000L, 20261229, 10 * 60 + 10)
        assertEquals(SessionPhase.ALERT, sm.phase)
    }

    @Test
    fun proximityWaveGatingIsSafeAcrossAllPhases() {
        val sm = SessionStateMachine(initialConfig = CoachConfig(proximityGestureEnabled = true))
        val t0 = 2_000_000L
        sm.tick(0.1f, t0, 20261229, 10 * 60)

        // Ignored in IDLE
        assertFalse(sm.onProximityWave(t0, 20261229, 10 * 60))
        assertEquals(SessionPhase.IDLE, sm.phase)

        // Starts break in ALERT
        sm.triggerAlertPreview(t0, 20261229, 10 * 60)
        assertTrue(sm.onProximityWave(t0, 20261229, 10 * 60))
        assertEquals(SessionPhase.ACTIVE, sm.phase)

        // Too early (< 3s) in ACTIVE is ignored
        sm.tick(0.5f, t0 + 500L, 20261229, 10 * 60)
        assertFalse(sm.onProximityWave(t0 + 500L, 20261229, 10 * 60))
        assertEquals(SessionPhase.ACTIVE, sm.phase)

        // After >= 3s completes move
        repeat(6) { i -> sm.tick(0.5f, t0 + (i + 2) * 500L, 20261229, 10 * 60) }
        assertTrue(sm.onProximityWave(t0 + 4000L, 20261229, 10 * 60))
        assertEquals(SessionPhase.COMPLETE, sm.phase)

        // Dismisses COMPLETE
        assertTrue(sm.onProximityWave(t0 + 4500L, 20261229, 10 * 60))
        assertEquals(SessionPhase.IDLE, sm.phase)
    }

    @Test
    fun bilateralHoldComputesSwitchAndMirroredRightSide() {
        val move = MoveCatalog.byId("neck_tilt")!!
        val left = SessionStateMachine.computeProgress(move, 10f)
        assertEquals(SubPhase.LEFT, left.subPhase)
        assertFalse(left.mirroredRight)

        val sw = SessionStateMachine.computeProgress(move, 26f)
        assertEquals(SubPhase.SWITCH, sw.subPhase)
        assertTrue(sw.mirroredRight)

        val right = SessionStateMachine.computeProgress(move, 35f)
        assertEquals(SubPhase.RIGHT, right.subPhase)
        assertTrue(right.mirroredRight)
    }

    @Test
    fun breathCyclesComputeAllFourPhases() {
        val move = MoveCatalog.byId("box_breathing")!!
        assertEquals(SubPhase.INHALE, SessionStateMachine.computeProgress(move, 1f).subPhase)
        assertEquals(SubPhase.HOLD_IN, SessionStateMachine.computeProgress(move, 5f).subPhase)
        assertEquals(SubPhase.EXHALE, SessionStateMachine.computeProgress(move, 9f).subPhase)
        assertEquals(SubPhase.HOLD_OUT, SessionStateMachine.computeProgress(move, 13f).subPhase)
    }

    @Test
    fun configRoundTripPreservesFields() {
        val cfg = CoachConfig(
            intervalMinutes = 60,
            activeWindow = ActiveWindow.W_09_21,
            chimeEnabled = false,
            proximityGestureEnabled = false,
            autoDimEnabled = false,
            paletteId = "night_amber"
        )
        val parsed = CoachConfig.parse(cfg.serialize())
        assertEquals(cfg, parsed)
        assertNotNull(CoachConfig.parse("bad"))
    }

    @Test
    fun midnightRolloverClearsDailyLog() {
        val sm = SessionStateMachine()
        sm.moveNow(1000L, 20261229, 11 * 60)
        sm.done(2000L, 20261229, 11 * 60)
        assertEquals(1, sm.log.totalCompleted)

        sm.tick(0.1f, 3000L, 20261230, 0)
        assertEquals(0, sm.log.totalCompleted)
        assertEquals(20261230, sm.log.dayKey)
    }
}
