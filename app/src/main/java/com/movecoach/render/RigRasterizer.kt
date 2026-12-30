package com.movecoach.render

import com.movecoach.core.SubPhase
import com.movecoach.rig.CueArrow
import com.movecoach.rig.EvaluatedSkeleton
import com.movecoach.rig.Facing
import com.movecoach.rig.JointId
import com.movecoach.rig.StageProp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renders stage props, a 2-pass outlined depth-sorted FK pixel character,
 * active-zone pulse rings, directional cue arrows, and eye/breath overlays.
 */
object RigRasterizer {

    fun drawProp(
        buf: PixelBuffer,
        prop: StageProp,
        centerX: Int,
        groundY: Int,
        palette: Palette,
        offsetX: Int = 0,
        mirroredRight: Boolean = false
    ) {
        val propDark = palette.colorAt(Palettes.PROP_DARK)
        val propMid = palette.colorAt(Palettes.PROP_MID)
        val propLight = palette.colorAt(Palettes.PROP_LIGHT)
        val outline = palette.colorAt(Palettes.OUTLINE)
        val dx = if (mirroredRight) -offsetX else offsetX
        val px = centerX + dx

        when (prop) {
            StageProp.CHAIR -> {
                val seatY = groundY - 22
                val seatX = px - 14
                buf.fillRect(seatX, seatY, 28, 3, propMid)
                buf.fillRect(seatX, seatY, 28, 1, propLight)
                buf.fillRect(seatX + 2, seatY + 3, 2, groundY - seatY - 3, propDark)
                buf.fillRect(seatX + 24, seatY + 3, 2, groundY - seatY - 3, propDark)
                // Backrest
                buf.fillRect(seatX + 1, seatY - 24, 3, 24, propDark)
                buf.fillRect(seatX + 1, seatY - 24, 2, 24, propMid)
                buf.strokeRect(seatX, seatY, 28, 3, outline)
            }
            StageProp.DESK -> {
                val topY = groundY - 40
                val x0 = if (dx >= 0) px - 4 else px - 28
                buf.fillRect(x0, topY, 32, 4, propMid)
                buf.fillRect(x0, topY, 32, 1, propLight)
                buf.fillRect(x0 + 3, topY + 4, 3, groundY - topY - 4, propDark)
                buf.fillRect(x0 + 26, topY + 4, 3, groundY - topY - 4, propDark)
                buf.strokeRect(x0, topY, 32, 4, outline)
            }
            StageProp.WALL -> {
                val x0 = if (dx >= 0) px else px - 8
                buf.fillRect(x0, groundY - 104, 8, 104, propDark)
                buf.fillRect(if (dx >= 0) x0 else x0 + 7, groundY - 104, 1, 104, propLight)
                for (ry in groundY - 96 until groundY step 14) {
                    buf.fillRect(x0 + 1, ry, 6, 1, propMid)
                }
            }
            StageProp.FLOOR_MAT -> {
                buf.fillRect(centerX - 48, groundY - 2, 96, 3, propMid)
                buf.fillRect(centerX - 47, groundY - 2, 94, 1, palette.colorAt(Palettes.ACCENT_MOVE_DIM))
            }
            StageProp.NONE, StageProp.EYE_TARGET, StageProp.BREATH_BOX -> Unit
        }
    }

    fun drawSkeleton(
        buf: PixelBuffer,
        skel: EvaluatedSkeleton,
        focusJoint: JointId,
        palette: Palette,
        animTimeSec: Float,
        highlightColorSlot: Int = Palettes.ACCENT_FOCUS
    ) {
        val outline = palette.colorAt(Palettes.OUTLINE)
        val topNear = palette.colorAt(Palettes.TOP_NEAR)
        val topFar = palette.colorAt(Palettes.TOP_FAR)
        val pantsNear = palette.colorAt(Palettes.PANTS_NEAR)
        val pantsFar = palette.colorAt(Palettes.PANTS_FAR)
        val skinNear = palette.colorAt(Palettes.SKIN_NEAR)
        val skinFar = palette.colorAt(Palettes.SKIN_FAR)
        val shoe = palette.colorAt(Palettes.SHOE)

        // Subtle ground shadow
        val shadowMinX = (skel.minX + 6f).roundToInt()
        val shadowMaxX = (skel.maxX - 6f).roundToInt()
        val shadowY = (skel.maxY - 1f).roundToInt()
        if (shadowMaxX > shadowMinX) {
            buf.fillRect(shadowMinX, shadowY, shadowMaxX - shadowMinX, 2, palette.colorAt(Palettes.OUTLINE))
        }

        val leftIsFar = skel.facing == Facing.SIDE_RIGHT

        // Pass 1: Silhouette outline
        val outlinePad = 1.2f
        drawLimb(buf, skel, JointId.L_SHOULDER, JointId.L_ELBOW, 3.0f + outlinePad, outline)
        drawLimb(buf, skel, JointId.L_ELBOW, JointId.L_WRIST, 2.5f + outlinePad, outline)
        drawLimb(buf, skel, JointId.R_SHOULDER, JointId.R_ELBOW, 3.0f + outlinePad, outline)
        drawLimb(buf, skel, JointId.R_ELBOW, JointId.R_WRIST, 2.5f + outlinePad, outline)
        drawLimb(buf, skel, JointId.L_HIP, JointId.L_KNEE, 3.8f + outlinePad, outline)
        drawLimb(buf, skel, JointId.L_KNEE, JointId.L_ANKLE, 3.2f + outlinePad, outline)
        drawLimb(buf, skel, JointId.R_HIP, JointId.R_KNEE, 3.8f + outlinePad, outline)
        drawLimb(buf, skel, JointId.R_KNEE, JointId.R_ANKLE, 3.2f + outlinePad, outline)
        val lAnk = skel.joint(JointId.L_ANKLE)
        val rAnk = skel.joint(JointId.R_ANKLE)
        buf.drawCapsule(lAnk.x, lAnk.y, skel.lFootTip.x, skel.lFootTip.y, 2.4f + outlinePad, outline)
        buf.drawCapsule(rAnk.x, rAnk.y, skel.rFootTip.x, skel.rFootTip.y, 2.4f + outlinePad, outline)
        drawLimb(buf, skel, JointId.PELVIS, JointId.LUMBAR, 5.2f + outlinePad, outline)
        drawLimb(buf, skel, JointId.LUMBAR, JointId.CHEST, 5.8f + outlinePad, outline)
        drawLimb(buf, skel, JointId.CHEST, JointId.NECK, 2.6f + outlinePad, outline)
        val head = skel.joint(JointId.HEAD)
        buf.drawCircleFilled(head.x.roundToInt(), head.y.roundToInt(), skel.headRadius + outlinePad, outline)

        // Pass 2: Depth-sorted shaded fill
        fun drawArm(shoulder: JointId, elbow: JointId, wrist: JointId, isFar: Boolean) {
            val sleeve = if (isFar) topFar else topNear
            val skin = if (isFar) skinFar else skinNear
            drawLimb(buf, skel, shoulder, elbow, 2.8f, sleeve)
            drawLimb(buf, skel, elbow, wrist, 2.3f, skin)
            val w = skel.joint(wrist)
            buf.drawCircleFilled(w.x.roundToInt(), w.y.roundToInt(), 2.1f, skin)
        }

        fun drawLeg(hip: JointId, knee: JointId, ankle: JointId, footTipX: Float, footTipY: Float, isFar: Boolean) {
            val pants = if (isFar) pantsFar else pantsNear
            drawLimb(buf, skel, hip, knee, 3.6f, pants)
            drawLimb(buf, skel, knee, ankle, 3.0f, pants)
            val a = skel.joint(ankle)
            buf.drawCapsule(a.x, a.y, footTipX, footTipY, 2.2f, shoe)
        }

        // Far limbs
        if (leftIsFar) {
            drawArm(JointId.L_SHOULDER, JointId.L_ELBOW, JointId.L_WRIST, true)
            drawLeg(JointId.L_HIP, JointId.L_KNEE, JointId.L_ANKLE, skel.lFootTip.x, skel.lFootTip.y, true)
        } else {
            drawArm(JointId.R_SHOULDER, JointId.R_ELBOW, JointId.R_WRIST, skel.facing == Facing.SIDE_LEFT)
            drawLeg(JointId.R_HIP, JointId.R_KNEE, JointId.R_ANKLE, skel.rFootTip.x, skel.rFootTip.y, skel.facing == Facing.SIDE_LEFT)
        }

        // Torso + belt
        drawLimb(buf, skel, JointId.PELVIS, JointId.LUMBAR, 5.0f, pantsNear)
        drawLimb(buf, skel, JointId.LUMBAR, JointId.CHEST, 5.6f, topNear)
        val lum = skel.joint(JointId.LUMBAR)
        buf.fillRect(lum.x.roundToInt() - 4, lum.y.roundToInt() - 1, 9, 2, shoe)
        drawLimb(buf, skel, JointId.CHEST, JointId.NECK, 2.4f, skinNear)

        // Head + directional face cue
        val hx = head.x.roundToInt()
        val hy = head.y.roundToInt()
        buf.drawCircleFilled(hx, hy, skel.headRadius, skinNear)
        // Hair cap
        buf.fillRect(hx - 4, hy - 5, 9, 3, shoe)
        when (skel.facing) {
            Facing.SIDE_RIGHT -> buf.fillRect(hx + 3, hy - 1, 2, 2, outline)
            Facing.SIDE_LEFT -> buf.fillRect(hx - 4, hy - 1, 2, 2, outline)
            Facing.FRONT -> {
                buf.setPixel(hx - 2, hy - 1, outline)
                buf.setPixel(hx + 2, hy - 1, outline)
            }
            Facing.THREE_QUARTER -> {
                buf.setPixel(hx - 1, hy - 1, outline)
                buf.setPixel(hx + 3, hy - 1, outline)
            }
        }

        // Near limbs
        if (leftIsFar) {
            drawLeg(JointId.R_HIP, JointId.R_KNEE, JointId.R_ANKLE, skel.rFootTip.x, skel.rFootTip.y, false)
            drawArm(JointId.R_SHOULDER, JointId.R_ELBOW, JointId.R_WRIST, false)
        } else {
            drawLeg(JointId.L_HIP, JointId.L_KNEE, JointId.L_ANKLE, skel.lFootTip.x, skel.lFootTip.y, false)
            drawArm(JointId.L_SHOULDER, JointId.L_ELBOW, JointId.L_WRIST, false)
        }

        // Active focus-zone subtle pulse
        val focus = skel.joint(focusJoint)
        val pulse = 0.5f + 0.5f * sin(animTimeSec * 4.5f)
        val ringR = 4.2f + pulse * 2.2f
        buf.drawCircleStroke(focus.x.roundToInt(), focus.y.roundToInt(), ringR, palette.colorAt(highlightColorSlot))

        // Directional motion cue arrow
        if (skel.cueArrow != CueArrow.NONE) {
            drawCueArrow(buf, skel.cueArrow, focus.x.roundToInt(), focus.y.roundToInt(), palette.colorAt(highlightColorSlot), animTimeSec)
        }
    }

    fun drawEyeOverlay(
        buf: PixelBuffer,
        cx: Int,
        cy: Int,
        animTimeSec: Float,
        palette: Palette
    ) {
        val accent = palette.colorAt(Palettes.ACCENT_RESET)
        val dim = palette.colorAt(Palettes.BORDER)
        val pulseR = 6f + 3f * (0.5f + 0.5f * sin(animTimeSec * 1.8f))
        buf.drawCircleStroke(cx, cy, 12f, dim)
        buf.drawCircleStroke(cx, cy, pulseR, accent)
        buf.drawCircleFilled(cx, cy, 2f, accent)
        BitmapFonts.drawText(buf, "LOOK FAR", cx, cy - 22, accent, align = BitmapFonts.Align.CENTER)
    }

    fun drawBreathBoxOverlay(
        buf: PixelBuffer,
        cx: Int,
        cy: Int,
        cycleProgress: Float,
        subPhase: SubPhase,
        palette: Palette
    ) {
        val half = 24
        val x0 = cx - half
        val y0 = cy - half
        val side = half * 2
        val dim = palette.colorAt(Palettes.BORDER)
        val accent = palette.colorAt(Palettes.ACCENT_RESET)
        val pri = palette.colorAt(Palettes.TEXT_PRI)

        buf.strokeRect(x0, y0, side + 1, side + 1, dim)
        val p = cycleProgress.coerceIn(0f, 1f)
        val (dotX, dotY) = when {
            p < 0.25f -> {
                val u = p / 0.25f
                x0 to (y0 + side - (u * side).roundToInt())
            }
            p < 0.5f -> {
                val u = (p - 0.25f) / 0.25f
                (x0 + (u * side).roundToInt()) to y0
            }
            p < 0.75f -> {
                val u = (p - 0.5f) / 0.25f
                (x0 + side) to (y0 + (u * side).roundToInt())
            }
            else -> {
                val u = (p - 0.75f) / 0.25f
                (x0 + side - (u * side).roundToInt()) to (y0 + side)
            }
        }
        buf.drawCircleFilled(dotX, dotY, 3.2f, accent)
        buf.drawCircleFilled(dotX, dotY, 1.4f, pri)

        val word = when (subPhase) {
            SubPhase.INHALE -> "IN"
            SubPhase.EXHALE -> "OUT"
            else -> "HOLD"
        }
        BitmapFonts.drawText(buf, word, cx, cy - 3, accent, align = BitmapFonts.Align.CENTER)
    }

    private fun drawLimb(
        buf: PixelBuffer,
        skel: EvaluatedSkeleton,
        aId: JointId,
        bId: JointId,
        radius: Float,
        argb: Int
    ) {
        val a = skel.joint(aId)
        val b = skel.joint(bId)
        buf.drawCapsule(a.x, a.y, b.x, b.y, radius, argb)
    }

    private fun drawCueArrow(
        buf: PixelBuffer,
        arrow: CueArrow,
        fx: Int,
        fy: Int,
        color: Int,
        animTimeSec: Float
    ) {
        val bob = (sin(animTimeSec * 5f) * 2f).roundToInt()
        when (arrow) {
            CueArrow.UP -> {
                val ax = (fx + 18).coerceIn(10, buf.width - 10)
                val ay = (fy - 6 + bob).coerceIn(16, buf.height - 16)
                buf.drawLine(ax, ay + 6, ax, ay - 6, color)
                buf.drawLine(ax, ay - 6, ax - 3, ay - 3, color)
                buf.drawLine(ax, ay - 6, ax + 3, ay - 3, color)
            }
            CueArrow.DOWN -> {
                val ax = (fx + 18).coerceIn(10, buf.width - 10)
                val ay = (fy + 4 - bob).coerceIn(16, buf.height - 16)
                buf.drawLine(ax, ay - 6, ax, ay + 6, color)
                buf.drawLine(ax, ay + 6, ax - 3, ay + 3, color)
                buf.drawLine(ax, ay + 6, ax + 3, ay + 3, color)
            }
            CueArrow.LEFT -> {
                val ax = (fx - 18 + bob).coerceIn(16, buf.width - 16)
                val ay = fy.coerceIn(16, buf.height - 16)
                buf.drawLine(ax + 6, ay, ax - 6, ay, color)
                buf.drawLine(ax - 6, ay, ax - 3, ay - 3, color)
                buf.drawLine(ax - 6, ay, ax - 3, ay + 3, color)
            }
            CueArrow.RIGHT -> {
                val ax = (fx + 18 - bob).coerceIn(16, buf.width - 16)
                val ay = fy.coerceIn(16, buf.height - 16)
                buf.drawLine(ax - 6, ay, ax + 6, ay, color)
                buf.drawLine(ax + 6, ay, ax + 3, ay - 3, color)
                buf.drawLine(ax + 6, ay, ax + 3, ay + 3, color)
            }
            CueArrow.ROTATE_CW, CueArrow.ROTATE_CCW -> {
                val dir = if (arrow == CueArrow.ROTATE_CW) 1.0 else -1.0
                val cx = (fx + 22).coerceIn(18, buf.width - 18)
                val cy = (fy - 8).coerceIn(18, buf.height - 18)
                for (i in 0..8) {
                    val a = animTimeSec * 2.5 * dir + i * 0.45 * dir
                    val px = (cx + cos(a) * 6.0).roundToInt()
                    val py = (cy + sin(a) * 6.0).roundToInt()
                    buf.setPixel(px, py, color)
                }
            }
            CueArrow.EXPAND -> {
                val spread = 12 + (bob + 2)
                buf.drawLine(fx - spread, fy, fx - spread + 4, fy - 3, color)
                buf.drawLine(fx - spread, fy, fx - spread + 4, fy + 3, color)
                buf.drawLine(fx + spread, fy, fx + spread - 4, fy - 3, color)
                buf.drawLine(fx + spread, fy, fx + spread - 4, fy + 3, color)
            }
            CueArrow.CONTRACT -> {
                val spread = 16 - (bob + 2)
                buf.drawLine(fx - spread, fy, fx - spread - 4, fy - 3, color)
                buf.drawLine(fx - spread, fy, fx - spread - 4, fy + 3, color)
                buf.drawLine(fx + spread, fy, fx + spread + 4, fy - 3, color)
                buf.drawLine(fx + spread, fy, fx + spread + 4, fy + 3, color)
            }
            CueArrow.NONE -> Unit
        }
    }
}
