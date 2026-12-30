package com.movecoach

import com.movecoach.core.CoachConfig
import com.movecoach.core.DailyCoverageLog
import com.movecoach.core.MoveCatalog
import com.movecoach.core.SessionPhase
import com.movecoach.core.SessionSnapshot
import com.movecoach.core.SessionStateMachine
import com.movecoach.render.CoachRenderer
import com.movecoach.render.HitAction
import com.movecoach.render.Palettes
import com.movecoach.render.PixelBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RendererSmokeTest {

    @Test
    fun rendersAllStatesAllMovesAndSettingsAcrossPalettesAndHeights() {
        val renderer = CoachRenderer()
        val config = CoachConfig()
        val log = DailyCoverageLog(dayKey = 20261229)

        for (virtualH in listOf(CoachRenderer.MIN_VIRTUAL_HEIGHT, CoachRenderer.MAX_VIRTUAL_HEIGHT)) {
            val buf = PixelBuffer(CoachRenderer.VIRTUAL_WIDTH, virtualH)
            for (palette in Palettes.ALL) {
                val idleSnap = SessionSnapshot(
                    phase = SessionPhase.IDLE,
                    currentMove = null,
                    nextDueInSec = 1234,
                    isQuietHours = false,
                    quietUntilMinuteOfDay = 540,
                    paused = false,
                    activeProgress = null,
                    log = log,
                    completedZone = null,
                    completeBannerSecLeft = 0f,
                    overdue = false
                )
                val idleTargets = renderer.render(buf, idleSnap, config, palette, "10:15", 1.2f, 0.06f, settingsOpen = false)
                assertTrue(idleTargets.any { it.action == HitAction.MOVE_NOW })
                assertTrue(idleTargets.any { it.action == HitAction.OPEN_SETTINGS })
                assertTrue(buf.pixels.toSet().size > 6)

                val firstMove = MoveCatalog.ALL.first()
                val alertSnap = idleSnap.copy(phase = SessionPhase.ALERT, currentMove = firstMove)
                val alertTargets = renderer.render(buf, alertSnap, config, palette, "10:45", 2.0f, 0.06f, settingsOpen = false)
                assertTrue(alertTargets.any { it.action == HitAction.START })
                assertTrue(alertTargets.any { it.action == HitAction.SWAP })
                assertTrue(alertTargets.any { it.action == HitAction.SNOOZE })
                assertNoOverlaps(alertTargets, virtualH)

                val completeSnap = idleSnap.copy(
                    phase = SessionPhase.COMPLETE,
                    currentMove = firstMove,
                    completedZone = firstMove.zone,
                    completeBannerSecLeft = 2.0f
                )
                val completeTargets = renderer.render(buf, completeSnap, config, palette, "10:46", 3.0f, 0.06f, settingsOpen = false)
                assertTrue(completeTargets.any { it.action == HitAction.DISMISS_COMPLETE })
                assertNoOverlaps(completeTargets, virtualH)

                val setTargets = renderer.render(buf, idleSnap, config, palette, "10:15", 1.0f, 0.06f, settingsOpen = true)
                assertTrue(setTargets.any { it.action == HitAction.SET_INTERVAL })
                assertTrue(setTargets.any { it.action == HitAction.SET_WAVE })
                assertTrue(setTargets.any { it.action == HitAction.TEST_ALERT })
                assertTrue(setTargets.any { it.action == HitAction.CLOSE_SETTINGS })
                assertNoOverlaps(setTargets, virtualH)
                val closeBtn = setTargets.first { it.action == HitAction.CLOSE_SETTINGS }
                assertEquals(HitAction.CLOSE_SETTINGS, renderer.hitTest(closeBtn.x + 2, closeBtn.y + 2))
            }
        }

        // ACTIVE across all 28 moves at peak hold (verifies ghost pose + tension ticks + comic arrows)
        val buf = PixelBuffer(CoachRenderer.VIRTUAL_WIDTH, CoachRenderer.MAX_VIRTUAL_HEIGHT)
        for (move in MoveCatalog.ALL) {
            val prog = SessionStateMachine.computeProgress(move, move.totalDurationSec * 0.55f)
            val snap = SessionSnapshot(
                phase = SessionPhase.ACTIVE,
                currentMove = move,
                nextDueInSec = 0,
                isQuietHours = false,
                quietUntilMinuteOfDay = 540,
                paused = false,
                activeProgress = prog,
                log = log,
                completedZone = null,
                completeBannerSecLeft = 0f,
                overdue = false
            )
            val targets = renderer.render(buf, snap, config, Palettes.WORKSHOP_DAY, "11:00", 1.5f, 0.06f, settingsOpen = false)
            assertNotNull(renderer.hitTest(targets.first { it.action == HitAction.DONE }.x + 6, targets.first { it.action == HitAction.DONE }.y + 6))
            assertNoOverlaps(targets, CoachRenderer.MAX_VIRTUAL_HEIGHT)
        }
    }

    private fun assertNoOverlaps(targets: List<com.movecoach.render.HitTarget>, virtualH: Int) {
        for (i in targets.indices) {
            val a = targets[i]
            assertTrue("Target $a out of bounds", a.x >= 0 && a.y >= 0 && a.x + a.w <= CoachRenderer.VIRTUAL_WIDTH && a.y + a.h <= virtualH)
            for (j in i + 1 until targets.size) {
                val b = targets[j]
                val overlapX = a.x < b.x + b.w && a.x + a.w > b.x
                val overlapY = a.y < b.y + b.h && a.y + a.h > b.y
                assertFalse("Overlapping targets: $a and $b", overlapX && overlapY)
            }
        }
    }
}
