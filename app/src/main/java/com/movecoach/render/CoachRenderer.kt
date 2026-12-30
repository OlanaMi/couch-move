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
 * Pure-Kotlin portrait instructional-comic UI renderer (`360 x virtualH`, `virtualH` in `600..800`).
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

        buf.clear(palette.colorAt(Palettes.BG_WALL))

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
        buf.fillRect(0, HEADER_H - 1, buf.width, 2, palette.colorAt(Palettes.OUTLINE))

        BitmapFonts.drawText(buf, clockText, 12, 15, palette.colorAt(Palettes.TEXT_PRI), scale = 2)

        val status = when {
            snap.phase == SessionPhase.ALERT -> if (snap.overdue) "DUE!" else "MOVE!"
            snap.isQuietHours -> "QUIET"
            else -> "${snap.log.totalCompleted} DONE"
        }
        val statusColor = when {
            snap.phase == SessionPhase.ALERT -> palette.colorAt(Palettes.ACCENT_ALERT)
            snap.isQuietHours -> palette.colorAt(Palettes.TEXT_DIM)
            else -> palette.colorAt(Palettes.ACCENT_MOVE)
        }
        BitmapFonts.drawText(buf, status, buf.width - 12, 15, statusColor, scale = 2, align = BitmapFonts.Align.RIGHT)

        if (config.proximityGestureEnabled && snap.phase == SessionPhase.IDLE) {
            BitmapFonts.drawText(buf, "WAVE", buf.width / 2, 19, palette.colorAt(Palettes.TEXT_DIM), scale = 1, align = BitmapFonts.Align.CENTER)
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
        val outline = palette.colorAt(Palettes.OUTLINE)
        val border = palette.colorAt(Palettes.BORDER)

        // Framed comic panel
        val panelX = PANEL_MARGIN_X
        val panelW = buf.width - PANEL_MARGIN_X * 2
        val panelTop = stageTop + PANEL_MARGIN_TOP
        val panelBottom = stageBottom - PANEL_MARGIN_BOTTOM
        val panelH = panelBottom - panelTop + 1

        // Subtle comic backdrop halftone strips
        buf.fillRect(panelX, panelTop, panelW, panelH, palette.colorAt(Palettes.BG_WALL))
        buf.fillRect(panelX + 3, panelTop + 3, panelW - 6, 36, palette.colorAt(Palettes.BG_SEAM), halftone = true)

        // Subtle horizontal speed/panel lines
        val seam = palette.colorAt(Palettes.BG_SEAM)
        for (y in panelTop + 44 until panelBottom - 26 step 44) {
            buf.fillRect(panelX + 4, y, panelW - 8, 1, seam)
        }

        // Ground strip
        val groundY = panelBottom - GROUND_INSET
        buf.fillRect(panelX, groundY, panelW, panelBottom - groundY + 1, palette.colorAt(Palettes.FLOOR_BASE))
        buf.fillRect(panelX, groundY, panelW, 2, palette.colorAt(Palettes.FLOOR_EDGE))
        buf.fillRect(panelX, groundY + 2, panelW, 1, outline)

        // Panel double-rule comic ink border
        buf.strokeRectThick(panelX, panelTop, panelW, panelH, 3, outline)
        buf.strokeRect(panelX + 3, panelTop + 3, panelW - 6, panelH - 6, border)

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

        // Auto-fit figure to fill almost all of the comic stage panel!
        val availW = (panelW - 20).toFloat()
        val availH = (groundY - (panelTop + CAPTION_CLEARANCE)).toFloat()
        val fit = PoseEvaluator.computeFitTransform(choreo, availW, availH, mirrored)
        val rigCenterX = cx + fit.centerOffsetX

        val sample = PoseEvaluator.sampleComic(choreo, cycleProgress, mirrored)
        val skel = PoseEvaluator.evaluate(sample.pose, rigCenterX, groundY.toFloat(), sample.cueArrow, scale = fit.scale)
        val ghostSkel = sample.ghostPose?.let {
            PoseEvaluator.evaluate(it, rigCenterX, groundY.toFloat(), sample.cueArrow, scale = fit.scale)
        }

        RigRasterizer.drawProp(
            buf = buf,
            prop = choreo.prop,
            centerX = rigCenterX.toInt(),
            groundY = groundY,
            scale = fit.scale,
            palette = palette,
            offsetX = choreo.propOffsetX,
            mirroredRight = mirrored
        )

        val showCues = snap.phase == SessionPhase.ALERT || snap.phase == SessionPhase.ACTIVE
        val focusSlot = when (move?.modality) {
            MoveModality.STRENGTH -> Palettes.ACCENT_STRENGTH
            MoveModality.RESET -> Palettes.ACCENT_RESET
            else -> if (snap.phase == SessionPhase.ALERT) Palettes.ACCENT_ALERT else Palettes.ACCENT_FOCUS
        }
        RigRasterizer.drawSkeleton(
            buf = buf,
            skel = skel,
            focusJoint = choreo.focusJoint,
            palette = palette,
            animTimeSec = animTimeSec,
            highlightColorSlot = focusSlot,
            showFocusCues = showCues,
            ghostSkeleton = ghostSkel
        )

        // Specialized overlays for Eye & Breath moves
        if (showCues) {
            when (choreo.prop) {
                StageProp.EYE_TARGET -> RigRasterizer.drawEyeOverlay(buf, cx, panelTop + 86, animTimeSec, palette)
                StageProp.BREATH_BOX -> {
                    val sub = snap.activeProgress?.subPhase ?: SubPhase.INHALE
                    RigRasterizer.drawBreathBoxOverlay(buf, cx, panelTop + 92, cycleProgress, sub, palette)
                }
                else -> Unit
            }
        }

        // Top-left comic caption box (keeps center height completely unobstructed!)
        when (snap.phase) {
            SessionPhase.IDLE -> {
                val text = if (snap.isQuietHours) {
                    val hh = snap.quietUntilMinuteOfDay / 60
                    val mm = snap.quietUntilMinuteOfDay % 60
                    String.format(Locale.US, "QUIET %02d:%02d", hh, mm)
                } else {
                    String.format(Locale.US, "NEXT %02d:%02d", snap.nextDueInSec / 60, snap.nextDueInSec % 60)
                }
                val totalSec = (config.intervalMinutes * 60).coerceAtLeast(1)
                val elapsedFrac = 1f - (snap.nextDueInSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
                drawComicCaptionBox(buf, panelX + 8, panelTop + 8, text, Palettes.TEXT_PRI, Palettes.ACCENT_MOVE, elapsedFrac, palette)
                hitTargets.add(HitTarget(HitAction.MOVE_NOW, panelX, panelTop, panelW, panelH))
            }

            SessionPhase.ALERT -> {
                val label = if (config.proximityGestureEnabled) "DUE · WAVE!" else "BREAK DUE!"
                drawComicCaptionBox(buf, panelX + 8, panelTop + 8, label, Palettes.ACCENT_ALERT, Palettes.ACCENT_ALERT, null, palette)
            }

            SessionPhase.ACTIVE -> {
                val p = snap.activeProgress
                if (p != null) {
                    val subSlot = when (p.subPhase) {
                        SubPhase.SWITCH -> Palettes.ACCENT_ALERT
                        SubPhase.INHALE, SubPhase.EXHALE, SubPhase.HOLD_IN, SubPhase.HOLD_OUT -> Palettes.ACCENT_RESET
                        else -> Palettes.ACCENT_FOCUS
                    }
                    val badge = if (snap.paused) "PAUSED" else p.subPhaseLabel
                    drawComicCaptionBox(buf, panelX + 8, panelTop + 8, badge, subSlot, subSlot, p.fraction, palette)
                }
            }

            SessionPhase.COMPLETE -> {
                drawComicCaptionBox(buf, panelX + 8, panelTop + 8, "NICE WORK!", Palettes.ACCENT_MOVE, Palettes.ACCENT_MOVE, 1f, palette)
            }
        }

        particles.render(buf, palette)
    }

    private fun drawComicCaptionBox(
        buf: PixelBuffer,
        x: Int,
        y: Int,
        text: String,
        textSlot: Int,
        barSlot: Int,
        progress: Float?,
        palette: Palette
    ) {
        val textW = BitmapFonts.measure(text, scale = 1)
        val boxW = maxOf(88, textW + 16)
        val boxH = if (progress != null) 22 else 17
        val outline = palette.colorAt(Palettes.OUTLINE)
        // Comic hard drop shadow
        buf.fillRect(x + 2, y + 2, boxW, boxH, outline)
        buf.fillRect(x, y, boxW, boxH, palette.colorAt(Palettes.CARD_BG))
        buf.strokeRectThick(x, y, boxW, boxH, 2, outline)
        BitmapFonts.drawText(buf, text, x + 8, y + 5, palette.colorAt(textSlot), scale = 1)
        if (progress != null) {
            val barX = x + 6
            val barY = y + 15
            val barW = boxW - 12
            buf.fillRect(barX, barY, barW, 3, palette.colorAt(Palettes.BORDER))
            buf.fillRect(barX, barY, (barW * progress.coerceIn(0f, 1f)).toInt(), 3, palette.colorAt(barSlot))
        }
    }

    private fun drawBottomDeck(
        buf: PixelBuffer,
        deckTop: Int,
        snap: SessionSnapshot,
        config: CoachConfig,
        palette: Palette
    ) {
        buf.fillRect(0, deckTop, buf.width, DECK_H, palette.colorAt(Palettes.CARD_BG))
        buf.fillRect(0, deckTop, buf.width, 2, palette.colorAt(Palettes.OUTLINE))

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
        BitmapFonts.drawText(buf, "TODAY COVERAGE", 10, deckTop + 10, palette.colorAt(Palettes.TEXT_DIM), scale = 1)

        // Single clean horizontal row of all 7 body zones
        val zones = BodyZone.values()
        val cellW = 46
        val gap = 4
        val startX = 7
        val zy = deckTop + 26
        val cellH = 44
        for (i in zones.indices) {
            val z = zones[i]
            val zx = startX + i * (cellW + gap)
            val count = snap.log.countFor(z)
            val fill = if (count > 0) palette.colorAt(Palettes.ACCENT_MOVE_DIM) else palette.colorAt(Palettes.BG_WALL)
            val border = if (count > 0) palette.colorAt(Palettes.ACCENT_MOVE) else palette.colorAt(Palettes.BORDER)
            buf.fillRect(zx + 2, zy + 2, cellW, cellH, palette.colorAt(Palettes.OUTLINE))
            buf.fillRect(zx, zy, cellW, cellH, fill)
            buf.strokeRectThick(zx, zy, cellW, cellH, 2, border)
            val txtCol = if (count > 0) palette.colorAt(Palettes.TEXT_PRI) else palette.colorAt(Palettes.TEXT_DIM)
            BitmapFonts.drawText(buf, z.code, zx + cellW / 2, zy + 8, txtCol, scale = 1, align = BitmapFonts.Align.CENTER)
            val pipText = if (count > 0) "${count}X" else "-"
            BitmapFonts.drawText(buf, pipText, zx + cellW / 2, zy + 22, border, scale = 2, align = BitmapFonts.Align.CENTER)
        }

        // Bold comic action row
        val btnY = deckTop + 84
        drawComicButton(buf, 8, btnY, 238, 52, "MOVE NOW", Palettes.ACCENT_MOVE, Palettes.OUTLINE, palette, HitAction.MOVE_NOW)
        drawComicButton(buf, 256, btnY, 96, 52, "SET", Palettes.PROP_MID, Palettes.TEXT_PRI, palette, HitAction.OPEN_SETTINGS)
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
        BitmapFonts.drawText(buf, name, cx, deckTop + 10, palette.colorAt(Palettes.TEXT_PRI), scale = 2, align = BitmapFonts.Align.CENTER)
        BitmapFonts.drawText(buf, meta, cx, deckTop + 32, palette.colorAt(Palettes.ACCENT_ALERT), scale = 1, align = BitmapFonts.Align.CENTER)

        val cue = if (config.proximityGestureEnabled) {
            "WAVE HAND OR TAP START"
        } else {
            move?.cue ?: ""
        }
        BitmapFonts.drawWrappedText(buf, cue, cx, deckTop + 48, 332, palette.colorAt(Palettes.TEXT_DIM), scale = 1, maxLines = 2)

        val btnY = deckTop + 84
        drawComicButton(buf, 8, btnY, 152, 52, "START", Palettes.ACCENT_MOVE, Palettes.OUTLINE, palette, HitAction.START)
        drawComicButton(buf, 168, btnY, 94, 52, "SWAP", Palettes.PROP_MID, Palettes.TEXT_PRI, palette, HitAction.SWAP)
        drawComicButton(buf, 270, btnY, 82, 52, "+10M", Palettes.PROP_DARK, Palettes.TEXT_PRI, palette, HitAction.SNOOZE)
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
        BitmapFonts.drawText(buf, name, 12, deckTop + 10, palette.colorAt(Palettes.TEXT_PRI), scale = 2)
        BitmapFonts.drawText(buf, "${rem}S", buf.width - 12, deckTop + 10, palette.colorAt(Palettes.ACCENT_FOCUS), scale = 2, align = BitmapFonts.Align.RIGHT)

        val cue = move?.cue ?: ""
        BitmapFonts.drawWrappedText(buf, cue, cx, deckTop + 31, 332, palette.colorAt(Palettes.TEXT_DIM), lineGap = 2, scale = 2, maxLines = 2)

        if (config.proximityGestureEnabled) {
            BitmapFonts.drawText(buf, "WAVE WHEN DONE", cx, deckTop + 70, palette.colorAt(Palettes.BORDER), scale = 1, align = BitmapFonts.Align.CENTER)
        }

        val btnY = deckTop + 84
        val pauseLabel = if (snap.paused) "GO" else "PAUSE"
        drawComicButton(buf, 8, btnY, 122, 52, pauseLabel, Palettes.PROP_MID, Palettes.TEXT_PRI, palette, HitAction.PAUSE_RESUME)
        drawComicButton(buf, 138, btnY, 96, 52, "SWAP", Palettes.PROP_DARK, Palettes.TEXT_PRI, palette, HitAction.SWAP)
        drawComicButton(buf, 242, btnY, 110, 52, "DONE", Palettes.ACCENT_MOVE, Palettes.OUTLINE, palette, HitAction.DONE)
    }

    private fun drawCompleteDeck(
        buf: PixelBuffer,
        deckTop: Int,
        snap: SessionSnapshot,
        palette: Palette
    ) {
        val cx = buf.width / 2
        val zoneLabel = snap.completedZone?.label ?: "MOVE"
        BitmapFonts.drawText(buf, "$zoneLabel +1", cx, deckTop + 18, palette.colorAt(Palettes.ACCENT_MOVE), scale = 2, align = BitmapFonts.Align.CENTER)
        BitmapFonts.drawText(buf, "TOTAL ${snap.log.totalCompleted} TODAY", cx, deckTop + 44, palette.colorAt(Palettes.TEXT_PRI), scale = 2, align = BitmapFonts.Align.CENTER)
        drawComicButton(buf, 70, deckTop + 82, 220, 52, "BACK", Palettes.PROP_MID, Palettes.TEXT_PRI, palette, HitAction.DISMISS_COMPLETE)
    }

    private fun drawSettingsOverlay(
        buf: PixelBuffer,
        config: CoachConfig,
        palette: Palette
    ) {
        hitTargets.clear()
        val mx = 16
        val my = 28
        val mw = buf.width - 32
        val mh = buf.height - 52
        val outline = palette.colorAt(Palettes.OUTLINE)

        buf.fillRect(mx + 4, my + 4, mw, mh, outline)
        buf.fillRect(mx, my, mw, mh, palette.colorAt(Palettes.CARD_BG))
        buf.strokeRectThick(mx, my, mw, mh, 3, outline)
        buf.strokeRect(mx + 3, my + 3, mw - 6, mh - 6, palette.colorAt(Palettes.BORDER))

        BitmapFonts.drawText(buf, "SETTINGS", mx + 16, my + 16, palette.colorAt(Palettes.TEXT_PRI), scale = 2)
        drawComicButton(buf, mx + mw - 72, my + 10, 58, 32, "X", Palettes.PROP_DARK, Palettes.TEXT_PRI, palette, HitAction.CLOSE_SETTINGS)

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

        var ry = my + 52
        val rowH = 48
        for ((label, value, action) in rows) {
            if (ry + rowH > my + mh - 66) break
            buf.fillRect(mx + 12, ry, mw - 24, rowH - 6, palette.colorAt(Palettes.BG_WALL))
            buf.strokeRectThick(mx + 12, ry, mw - 24, rowH - 6, 2, palette.colorAt(Palettes.BORDER))
            BitmapFonts.drawText(buf, label, mx + 22, ry + 14, palette.colorAt(Palettes.TEXT_DIM), scale = 2)
            BitmapFonts.drawText(buf, value, mx + mw - 22, ry + 14, palette.colorAt(Palettes.ACCENT_MOVE), scale = 2, align = BitmapFonts.Align.RIGHT)
            hitTargets.add(HitTarget(action, mx + 12, ry, mw - 24, rowH - 6))
            ry += rowH
        }

        drawComicButton(buf, mx + 12, my + mh - 58, mw - 24, 46, "TEST ALERT", Palettes.ACCENT_ALERT, Palettes.OUTLINE, palette, HitAction.TEST_ALERT)
    }

    private fun drawComicButton(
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
        val outline = palette.colorAt(Palettes.OUTLINE)
        buf.fillRect(x + 3, y + 3, w, h, outline)
        buf.fillRoundedRect(x, y, w, h, palette.colorAt(bgSlot))
        buf.strokeRectThick(x, y, w, h, 2, outline)
        val scale = 2
        BitmapFonts.drawText(
            buf,
            label,
            x + w / 2,
            y + (h - BitmapFonts.LINE_HEIGHT * scale) / 2,
            palette.colorAt(textSlot),
            scale = scale,
            align = BitmapFonts.Align.CENTER
        )
        hitTargets.add(HitTarget(action, x, y, w, h))
    }

    companion object {
        const val VIRTUAL_WIDTH = 360
        const val MIN_VIRTUAL_HEIGHT = 600
        const val MAX_VIRTUAL_HEIGHT = 800
        const val HEADER_H = 44
        const val DECK_H = 148
        const val PANEL_MARGIN_X = 8
        const val PANEL_MARGIN_TOP = 6
        const val PANEL_MARGIN_BOTTOM = 6
        const val GROUND_INSET = 16
        const val CAPTION_CLEARANCE = 26
    }
}
