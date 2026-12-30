package com.movecoach.render

import com.movecoach.core.BodyZone
import com.movecoach.core.CoachConfig
import com.movecoach.core.MoveModality
import com.movecoach.core.MoveSpec
import com.movecoach.core.SessionPhase
import com.movecoach.core.SessionSnapshot
import com.movecoach.core.SubPhase
import com.movecoach.rig.MoveChoreographies
import com.movecoach.rig.PoseEvaluator
import com.movecoach.rig.StageProp
import java.util.Locale

enum class HitAction {
    MOVE_NOW,
    OPEN_SETTINGS,
    START,
    SWAP,
    SNOOZE,
    PAUSE_RESUME,
    DONE,
    DISMISS_COMPLETE,
    CLOSE_SETTINGS,
    SET_INTERVAL,
    SET_WINDOW,
    SET_POSTURE,
    SET_MODALITY,
    SET_THEME,
    SET_CHIME,
    SET_WAVE,
    SET_AUTODIM,
    TEST_ALERT
}

data class HitTarget(
    val action: HitAction,
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int
) {
    fun contains(px: Int, py: Int): Boolean =
        px >= x && px < x + w && py >= y && py < y + h
}

/**
 * Pure-Kotlin portrait UI renderer (`180 x virtualH`, `virtualH` in `320..400`).
 * Emits exact integer [HitTarget] rectangles for touch hit-testing.
 */
class CoachRenderer {
    val particles = ParticleSystem()
    private val hitTargets = mutableListOf<HitTarget>()
    private var lastPhase: SessionPhase = SessionPhase.IDLE

    fun hitTest(vx: Int, vy: Int): HitAction? {
        for (i in hitTargets.lastIndex downTo 0) {
            val t = hitTargets[i]
            if (t.contains(vx, vy)) return t.action
        }
        return null
    }

    fun currentHitTargets(): List<HitTarget> = hitTargets.toList()

    fun render(
        buf: PixelBuffer,
        snap: SessionSnapshot,
        config: CoachConfig,
        palette: Palette,
        clockText: String,
        animTimeSec: Float,
        dtSec: Float,
        settingsOpen: Boolean
    ): List<HitTarget> {
        hitTargets.clear()
        particles.update(dtSec)

        if (lastPhase != SessionPhase.COMPLETE && snap.phase == SessionPhase.COMPLETE) {
            val stageTop = HEADER_H + 1
            val stageBottom = buf.height - DECK_H - 1
            particles.spawnCelebrationBurst(buf.width / 2f, ((stageTop + stageBottom) / 2f))
        }
        lastPhase = snap.phase

        val bg = palette.colorAt(Palettes.BG_WALL)
        buf.clear(bg)

        drawHeader(buf, snap, config, palette, clockText)

        val stageTop = HEADER_H + 1
        val stageBottom = buf.height - DECK_H - 1
        drawStage(buf, stageTop, stageBottom, snap, config, palette, animTimeSec)

        val deckTop = buf.height - DECK_H
        drawBottomDeck(buf, deckTop, snap, config, palette)

        if (settingsOpen) {
            drawSettingsOverlay(buf, config, palette)
        }

        return hitTargets.toList()
    }

    private fun drawHeader(
        buf: PixelBuffer,
        snap: SessionSnapshot,
        config: CoachConfig,
        palette: Palette,
        clockText: String
    ) {
        buf.fillRect(0, 0, buf.width, HEADER_H, palette.colorAt(Palettes.CARD_BG))
        buf.fillRect(0, HEADER_H, buf.width, 1, palette.colorAt(Palettes.BORDER))

        BitmapFonts.drawText(buf, clockText, 8, 9, palette.colorAt(Palettes.TEXT_PRI))

        val status = when {
            snap.phase == SessionPhase.ALERT -> if (snap.overdue) "DUE" else "MOVE!"
            snap.isQuietHours -> "QUIET"
            else -> "${snap.log.totalCompleted} DONE"
        }
        val statusColor = when {
            snap.phase == SessionPhase.ALERT -> palette.colorAt(Palettes.ACCENT_ALERT)
            snap.isQuietHours -> palette.colorAt(Palettes.TEXT_DIM)
            else -> palette.colorAt(Palettes.ACCENT_MOVE)
        }
        BitmapFonts.drawText(buf, status, buf.width - 8, 9, statusColor, align = BitmapFonts.Align.RIGHT)

        if (config.proximityGestureEnabled && snap.phase == SessionPhase.IDLE) {
            BitmapFonts.drawText(buf, "W", buf.width / 2, 9, palette.colorAt(Palettes.TEXT_DIM), align = BitmapFonts.Align.CENTER)
        }
    }

    private fun drawStage(
        buf: PixelBuffer,
        stageTop: Int,
        stageBottom: Int,
        snap: SessionSnapshot,
        config: CoachConfig,
        palette: Palette,
        animTimeSec: Float
    ) {
        val stageH = stageBottom - stageTop + 1
        val seam = palette.colorAt(Palettes.BG_SEAM)
        for (y in stageTop + 16 until stageBottom - 20 step 22) {
            buf.fillRect(0, y, buf.width, 1, seam)
        }

        val groundY = stageBottom - 16
        buf.fillRect(0, groundY, buf.width, stageBottom - groundY + 1, palette.colorAt(Palettes.FLOOR_BASE))
        buf.fillRect(0, groundY, buf.width, 1, palette.colorAt(Palettes.FLOOR_EDGE))

        val cx = buf.width / 2
        val move = snap.currentMove
        val choreo = when (snap.phase) {
            SessionPhase.IDLE -> MoveChoreographies.IDLE_BREATHE
            SessionPhase.COMPLETE -> MoveChoreographies.CELEBRATE
            SessionPhase.ALERT, SessionPhase.ACTIVE -> MoveChoreographies.get(move?.choreographyId ?: "idle_breathe")
        }

        val cycleProgress = when (snap.phase) {
            SessionPhase.ACTIVE -> snap.activeProgress?.cycleProgress ?: 0f
            SessionPhase.ALERT -> (animTimeSec % choreo.cycleSec) / choreo.cycleSec
            SessionPhase.COMPLETE -> (animTimeSec % choreo.cycleSec) / choreo.cycleSec
            SessionPhase.IDLE -> (animTimeSec % choreo.cycleSec) / choreo.cycleSec
        }
        val mirrored = if (snap.phase == SessionPhase.ACTIVE) {
            snap.activeProgress?.mirroredRight ?: false
        } else {
            false
        }

        val (pose, arrow) = PoseEvaluator.sample(choreo, cycleProgress, mirrored)
        val propOffset = choreo.propOffsetX.toInt()
        val rigCenterX = if (choreo.prop == StageProp.WALL || choreo.prop == StageProp.DESK) {
            if (mirrored) cx + 10 else cx - 10
        } else {
            cx
        }
        val skel = PoseEvaluator.evaluate(pose, rigCenterX.toFloat(), groundY.toFloat(), arrow, scale = 1f)

        RigRasterizer.drawProp(buf, choreo.prop, rigCenterX, groundY, palette, propOffset, mirrored)

        val focusSlot = when (move?.modality) {
            MoveModality.STRENGTH -> Palettes.ACCENT_STRENGTH
            MoveModality.RESET -> Palettes.ACCENT_RESET
            else -> if (snap.phase == SessionPhase.ALERT) Palettes.ACCENT_ALERT else Palettes.ACCENT_FOCUS
        }
        RigRasterizer.drawSkeleton(buf, skel, choreo.focusJoint, palette, animTimeSec, focusSlot)

        // Specialized overlays for Eye & Breath moves
        if (snap.phase == SessionPhase.ACTIVE || snap.phase == SessionPhase.ALERT) {
            when (choreo.prop) {
                StageProp.EYE_TARGET -> RigRasterizer.drawEyeOverlay(buf, cx, stageTop + 42, animTimeSec, palette)
                StageProp.BREATH_BOX -> {
                    val sub = snap.activeProgress?.subPhase ?: SubPhase.INHALE
                    RigRasterizer.drawBreathBoxOverlay(buf, cx, stageTop + 44, cycleProgress, sub, palette)
                }
                else -> Unit
            }
        }

        // Top-of-stage badge
        when (snap.phase) {
            SessionPhase.IDLE -> {
                val mins = snap.nextDueInSec / 60
                val secs = snap.nextDueInSec % 60
                val text = if (snap.isQuietHours) {
                    val hh = snap.quietUntilMinuteOfDay / 60
                    val mm = snap.quietUntilMinuteOfDay % 60
                    String.format(Locale.US, "QUIET TIL %02d:%02d", hh, mm)
                } else {
                    String.format(Locale.US, "NEXT %02d:%02d", mins, secs)
                }
                BitmapFonts.drawText(buf, text, cx, stageTop + 8, palette.colorAt(Palettes.TEXT_DIM), align = BitmapFonts.Align.CENTER)
                val barW = 120
                val barX = cx - barW / 2
                val barY = stageTop + 19
                val totalSec = (config.intervalMinutes * 60).coerceAtLeast(1)
                val elapsedFrac = 1f - (snap.nextDueInSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
                buf.fillRect(barX, barY, barW, 3, palette.colorAt(Palettes.BORDER))
                buf.fillRect(barX, barY, (barW * elapsedFrac).toInt(), 3, palette.colorAt(Palettes.ACCENT_MOVE))
                // Tapping the stage in IDLE starts a break right away
                hitTargets.add(HitTarget(HitAction.MOVE_NOW, 0, stageTop, buf.width, stageH))
            }

            SessionPhase.ALERT -> {
                val label = if (config.proximityGestureEnabled) "BREAK DUE · WAVE" else "BREAK DUE"
                BitmapFonts.drawText(buf, label, cx, stageTop + 8, palette.colorAt(Palettes.ACCENT_ALERT), align = BitmapFonts.Align.CENTER)
            }

            SessionPhase.ACTIVE -> {
                val p = snap.activeProgress
                if (p != null) {
                    val subColor = when (p.subPhase) {
                        SubPhase.SWITCH -> palette.colorAt(Palettes.ACCENT_ALERT)
                        SubPhase.INHALE, SubPhase.EXHALE, SubPhase.HOLD_IN, SubPhase.HOLD_OUT -> palette.colorAt(Palettes.ACCENT_RESET)
                        else -> palette.colorAt(Palettes.ACCENT_FOCUS)
                    }
                    val badge = if (snap.paused) "PAUSED" else p.subPhaseLabel
                    BitmapFonts.drawText(buf, badge, cx, stageTop + 8, subColor, align = BitmapFonts.Align.CENTER)
                    val barW = 140
                    val barX = cx - barW / 2
                    val barY = stageTop + 19
                    buf.fillRect(barX, barY, barW, 4, palette.colorAt(Palettes.BORDER))
                    buf.fillRect(barX, barY, (barW * p.fraction).toInt(), 4, subColor)
                }
            }

            SessionPhase.COMPLETE -> {
                BitmapFonts.drawText(buf, "NICE WORK!", cx, stageTop + 10, palette.colorAt(Palettes.ACCENT_MOVE), align = BitmapFonts.Align.CENTER)
            }
        }

        particles.render(buf, palette)
    }

    private fun drawBottomDeck(
        buf: PixelBuffer,
        deckTop: Int,
        snap: SessionSnapshot,
        config: CoachConfig,
        palette: Palette
    ) {
        buf.fillRect(0, deckTop, buf.width, DECK_H, palette.colorAt(Palettes.CARD_BG))
        buf.fillRect(0, deckTop, buf.width, 1, palette.colorAt(Palettes.BORDER))

        when (snap.phase) {
            SessionPhase.IDLE -> drawIdleDeck(buf, deckTop, snap, palette)
            SessionPhase.ALERT -> drawAlertDeck(buf, deckTop, snap.currentMove, config, palette)
            SessionPhase.ACTIVE -> drawActiveDeck(buf, deckTop, snap, config, palette)
            SessionPhase.COMPLETE -> drawCompleteDeck(buf, deckTop, snap, palette)
        }
    }

    private fun drawIdleDeck(
        buf: PixelBuffer,
        deckTop: Int,
        snap: SessionSnapshot,
        palette: Palette
    ) {
        BitmapFonts.drawText(buf, "TODAY COVERAGE", 8, deckTop + 7, palette.colorAt(Palettes.TEXT_DIM))

        // 7-zone pip strip (4 on row 1, 3 on row 2)
        val zones = BodyZone.values()
        val cellW = 39
        val startX = 8
        for (i in zones.indices) {
            val z = zones[i]
            val row = if (i < 4) 0 else 1
            val col = if (i < 4) i else i - 4
            val zx = startX + col * (cellW + 3)
            val zy = deckTop + 20 + row * 24
            val count = snap.log.countFor(z)
            val fill = if (count > 0) palette.colorAt(Palettes.ACCENT_MOVE_DIM) else palette.colorAt(Palettes.BG_WALL)
            val border = if (count > 0) palette.colorAt(Palettes.ACCENT_MOVE) else palette.colorAt(Palettes.BORDER)
            buf.fillRect(zx, zy, cellW, 20, fill)
            buf.strokeRect(zx, zy, cellW, 20, border)
            val txtCol = if (count > 0) palette.colorAt(Palettes.TEXT_PRI) else palette.colorAt(Palettes.TEXT_DIM)
            BitmapFonts.drawText(buf, z.code, zx + cellW / 2, zy + 3, txtCol, align = BitmapFonts.Align.CENTER)
            val pipText = if (count > 0) "${count}X" else "-"
            BitmapFonts.drawText(buf, pipText, zx + cellW / 2, zy + 12, border, align = BitmapFonts.Align.CENTER)
        }

        // Action row
        val btnY = deckTop + 76
        drawButton(buf, 8, btnY, 114, 30, "MOVE NOW", Palettes.ACCENT_MOVE, Palettes.OUTLINE, palette, HitAction.MOVE_NOW)
        drawButton(buf, 128, btnY, 44, 30, "SET", Palettes.PROP_MID, Palettes.TEXT_PRI, palette, HitAction.OPEN_SETTINGS)
    }

    private fun drawAlertDeck(
        buf: PixelBuffer,
        deckTop: Int,
        move: MoveSpec?,
        config: CoachConfig,
        palette: Palette
    ) {
        val cx = buf.width / 2
        val name = move?.name ?: "MOVE BREAK"
        val meta = if (move != null) {
            "${move.zone.label} · ${move.posture.label} · ${move.totalDurationSec}S"
        } else {
            ""
        }
        BitmapFonts.drawText(buf, name, cx, deckTop + 8, palette.colorAt(Palettes.TEXT_PRI), align = BitmapFonts.Align.CENTER)
        BitmapFonts.drawText(buf, meta, cx, deckTop + 20, palette.colorAt(Palettes.ACCENT_ALERT), align = BitmapFonts.Align.CENTER)

        val cue = if (config.proximityGestureEnabled) {
            "WAVE HAND OR TAP START"
        } else {
            move?.cue ?: ""
        }
        BitmapFonts.drawWrappedText(buf, cue, cx, deckTop + 34, 164, palette.colorAt(Palettes.TEXT_DIM), maxLines = 2)

        val btnY = deckTop + 74
        drawButton(buf, 8, btnY, 72, 32, "START", Palettes.ACCENT_MOVE, Palettes.OUTLINE, palette, HitAction.START)
        drawButton(buf, 84, btnY, 44, 32, "SWAP", Palettes.PROP_MID, Palettes.TEXT_PRI, palette, HitAction.SWAP)
        drawButton(buf, 132, btnY, 40, 32, "+10M", Palettes.PROP_DARK, Palettes.TEXT_PRI, palette, HitAction.SNOOZE)
    }

    private fun drawActiveDeck(
        buf: PixelBuffer,
        deckTop: Int,
        snap: SessionSnapshot,
        config: CoachConfig,
        palette: Palette
    ) {
        val cx = buf.width / 2
        val move = snap.currentMove
        val name = move?.name ?: "MOVE"
        val rem = snap.activeProgress?.remainingSec ?: 0
        BitmapFonts.drawText(buf, name, 8, deckTop + 8, palette.colorAt(Palettes.TEXT_PRI))
        BitmapFonts.drawText(buf, "${rem}S", buf.width - 8, deckTop + 8, palette.colorAt(Palettes.ACCENT_FOCUS), align = BitmapFonts.Align.RIGHT)

        val cue = move?.cue ?: ""
        BitmapFonts.drawWrappedText(buf, cue, cx, deckTop + 24, 164, palette.colorAt(Palettes.TEXT_DIM), maxLines = 2)

        if (config.proximityGestureEnabled) {
            BitmapFonts.drawText(buf, "WAVE WHEN DONE", cx, deckTop + 54, palette.colorAt(Palettes.BORDER), align = BitmapFonts.Align.CENTER)
        }

        val btnY = deckTop + 74
        val pauseLabel = if (snap.paused) "RESUME" else "PAUSE"
        drawButton(buf, 8, btnY, 64, 32, pauseLabel, Palettes.PROP_MID, Palettes.TEXT_PRI, palette, HitAction.PAUSE_RESUME)
        drawButton(buf, 76, btnY, 44, 32, "SWAP", Palettes.PROP_DARK, Palettes.TEXT_PRI, palette, HitAction.SWAP)
        drawButton(buf, 124, btnY, 48, 32, "DONE", Palettes.ACCENT_MOVE, Palettes.OUTLINE, palette, HitAction.DONE)
    }

    private fun drawCompleteDeck(
        buf: PixelBuffer,
        deckTop: Int,
        snap: SessionSnapshot,
        palette: Palette
    ) {
        val cx = buf.width / 2
        val zoneLabel = snap.completedZone?.label ?: "MOVE"
        BitmapFonts.drawText(buf, "$zoneLabel +1", cx, deckTop + 18, palette.colorAt(Palettes.ACCENT_MOVE), align = BitmapFonts.Align.CENTER)
        BitmapFonts.drawText(buf, "TOTAL ${snap.log.totalCompleted} TODAY", cx, deckTop + 34, palette.colorAt(Palettes.TEXT_PRI), align = BitmapFonts.Align.CENTER)
        drawButton(buf, 36, deckTop + 68, 108, 32, "BACK", Palettes.PROP_MID, Palettes.TEXT_PRI, palette, HitAction.DISMISS_COMPLETE)
    }

    private fun drawSettingsOverlay(
        buf: PixelBuffer,
        config: CoachConfig,
        palette: Palette
    ) {
        hitTargets.clear()
        val mx = 8
        val my = 18
        val mw = buf.width - 16
        val mh = buf.height - 32
        buf.fillRect(mx, my, mw, mh, palette.colorAt(Palettes.CARD_BG))
        buf.strokeRect(mx, my, mw, mh, palette.colorAt(Palettes.BORDER))

        BitmapFonts.drawText(buf, "SETTINGS", mx + 8, my + 8, palette.colorAt(Palettes.TEXT_PRI))
        drawButton(buf, mx + mw - 42, my + 4, 36, 16, "X", Palettes.PROP_DARK, Palettes.TEXT_PRI, palette, HitAction.CLOSE_SETTINGS)

        val rows = listOf(
            Triple("INTERVAL", "${config.intervalMinutes}M", HitAction.SET_INTERVAL),
            Triple("WINDOW", config.activeWindow.label, HitAction.SET_WINDOW),
            Triple("POSTURE", config.postureFilter.label, HitAction.SET_POSTURE),
            Triple("MIX", config.modalityFilter.label, HitAction.SET_MODALITY),
            Triple("THEME", Palettes.byId(config.paletteId).displayName, HitAction.SET_THEME),
            Triple("CHIME", if (config.chimeEnabled) "ON" else "OFF", HitAction.SET_CHIME),
            Triple("WAVE", if (config.proximityGestureEnabled) "ON" else "OFF", HitAction.SET_WAVE),
            Triple("AUTO DIM", if (config.autoDimEnabled) "ON" else "OFF", HitAction.SET_AUTODIM)
        )

        var ry = my + 26
        val rowH = 24
        for ((label, value, action) in rows) {
            if (ry + rowH > my + mh - 36) break
            buf.fillRect(mx + 6, ry, mw - 12, rowH - 2, palette.colorAt(Palettes.BG_WALL))
            buf.strokeRect(mx + 6, ry, mw - 12, rowH - 2, palette.colorAt(Palettes.BORDER))
            BitmapFonts.drawText(buf, label, mx + 12, ry + 8, palette.colorAt(Palettes.TEXT_DIM))
            BitmapFonts.drawText(buf, value, mx + mw - 12, ry + 8, palette.colorAt(Palettes.ACCENT_MOVE), align = BitmapFonts.Align.RIGHT)
            hitTargets.add(HitTarget(action, mx + 6, ry, mw - 12, rowH - 2))
            ry += rowH
        }

        drawButton(buf, mx + 6, my + mh - 32, mw - 12, 24, "TEST ALERT", Palettes.ACCENT_ALERT, Palettes.OUTLINE, palette, HitAction.TEST_ALERT)
    }

    private fun drawButton(
        buf: PixelBuffer,
        x: Int,
        y: Int,
        w: Int,
        h: Int,
        label: String,
        bgSlot: Int,
        textSlot: Int,
        palette: Palette,
        action: HitAction
    ) {
        buf.fillRoundedRect(x, y, w, h, palette.colorAt(bgSlot))
        buf.strokeRect(x, y, w, h, palette.colorAt(Palettes.OUTLINE))
        BitmapFonts.drawText(
            buf,
            label,
            x + w / 2,
            y + (h - BitmapFonts.LINE_HEIGHT) / 2,
            palette.colorAt(textSlot),
            align = BitmapFonts.Align.CENTER
        )
        hitTargets.add(HitTarget(action, x, y, w, h))
    }

    companion object {
        const val VIRTUAL_WIDTH = 180
        const val MIN_VIRTUAL_HEIGHT = 320
        const val MAX_VIRTUAL_HEIGHT = 400
        const val HEADER_H = 26
        const val DECK_H = 116
    }
}
