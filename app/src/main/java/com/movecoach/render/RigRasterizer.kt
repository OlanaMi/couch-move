package com.movecoach.render

import com.movecoach.core.SubPhase
import com.movecoach.rig.CueArrow
import com.movecoach.rig.EvaluatedSkeleton
import com.movecoach.rig.Facing
import com.movecoach.rig.JointId
import com.movecoach.rig.StageProp
import com.movecoach.rig.Vec2
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * High-detail RPG / graphic-novel pixel-art rasterizer driven by [SpriteCanvas]
 * and handcrafted [HeadSprites].
 *
 * All character geometry is drawn onto a crisp low-resolution art-pixel grid,
 * outlined with material-aware 4-connected sel-out + selective internal seams,
 * and blitted onto [PixelBuffer] using exact integer `intScale x intScale` blocks.
 */
object RigRasterizer {

    fun drawProp(
        buf: PixelBuffer,
        prop: StageProp,
        centerX: Int,
        groundY: Int,
        scale: Float,
        palette: Palette,
        offsetX: Float = 0f,
        mirroredRight: Boolean = false
    ) {
        val propDark = palette.colorAt(Palettes.PROP_DARK)
        val propMid = palette.colorAt(Palettes.PROP_MID)
        val propLight = palette.colorAt(Palettes.PROP_LIGHT)
        val outline = palette.colorAt(Palettes.OUTLINE)
        val s = scale.roundToInt().coerceAtLeast(1)
        val dx = ((if (mirroredRight) -offsetX else offsetX) * s).roundToInt()
        val px = centerX + dx

        when (prop) {
            StageProp.CHAIR -> {
                val seatW = 24 * s
                val seatH = 3 * s
                val seatY = groundY - 14 * s
                val seatX = px - seatW / 2
                val legW = 2 * s
                val backW = 3 * s
                val backH = 16 * s

                buf.fillRect(seatX + 2 * s, seatY + seatH, legW, groundY - seatY - seatH, propDark)
                buf.strokeRectThick(seatX + 2 * s, seatY + seatH, legW, groundY - seatY - seatH, max(1, s / 2), outline)
                val rLegX = seatX + seatW - legW - 2 * s
                buf.fillRect(rLegX, seatY + seatH, legW, groundY - seatY - seatH, propDark)
                buf.strokeRectThick(rLegX, seatY + seatH, legW, groundY - seatY - seatH, max(1, s / 2), outline)

                buf.fillRect(seatX + s, seatY - backH, backW, backH, propMid)
                buf.fillRect(seatX + s, seatY - backH, max(2, s / 2), backH, propLight)
                buf.strokeRectThick(seatX + s, seatY - backH, backW, backH, max(1, s / 2), outline)

                buf.fillRect(seatX, seatY, seatW, seatH, propMid)
                buf.fillRect(seatX, seatY, seatW, max(2, s), propLight)
                buf.strokeRectThick(seatX, seatY, seatW, seatH, max(1, s / 2), outline)
            }

            StageProp.DESK -> {
                val topW = 26 * s
                val topH = 4 * s
                val topY = groundY - 25 * s
                val x0 = if (dx >= 0) px - 4 * s else px - 22 * s
                val legW = 3 * s

                buf.fillRect(x0 + 2 * s, topY + topH, legW, groundY - topY - topH, propDark)
                buf.strokeRectThick(x0 + 2 * s, topY + topH, legW, groundY - topY - topH, max(1, s / 2), outline)
                val rLegX = x0 + topW - legW - 2 * s
                buf.fillRect(rLegX, topY + topH, legW, groundY - topY - topH, propDark)
                buf.strokeRectThick(rLegX, topY + topH, legW, groundY - topY - topH, max(1, s / 2), outline)

                buf.fillRect(x0, topY, topW, topH, propMid)
                buf.fillRect(x0, topY, topW, max(2, s), propLight)
                buf.strokeRectThick(x0, topY, topW, topH, max(1, s / 2), outline)
            }

            StageProp.WALL -> {
                val wallW = 8 * s
                val wallH = 68 * s
                val x0 = if (dx >= 0) px else px - wallW
                val y0 = (groundY - wallH).coerceAtLeast(52)
                val h = groundY - y0
                buf.fillRect(x0, y0, wallW, h, propDark)
                val bevelX = if (dx >= 0) x0 else x0 + wallW - s
                buf.fillRect(bevelX, y0, s, h, propLight)
                for (ry in y0 + 10 * s until groundY step 10 * s) {
                    buf.fillRect(x0 + 2, ry, wallW - 4, max(2, s / 2), propMid)
                }
                buf.strokeRectThick(x0, y0, wallW, h, max(1, s / 2), outline)
            }

            StageProp.FLOOR_MAT -> {
                val matW = minOf(buf.width - 36, 62 * s)
                val matH = max(5, 2 * s)
                val x0 = centerX - matW / 2
                val y0 = groundY - matH + 1
                buf.fillRect(x0, y0, matW, matH, propMid)
                buf.fillRect(x0 + 2, y0 + 1, matW - 4, max(2, matH / 2), palette.colorAt(Palettes.ACCENT_MOVE_DIM))
                buf.strokeRectThick(x0, y0, matW, matH, 1, outline)
            }

            StageProp.NONE, StageProp.EYE_TARGET, StageProp.BREATH_BOX -> Unit
        }
    }

    /**
     * Renders the RPG character (and optional halftone ghost start-pose) using
     * [SpriteCanvas] + morphological sel-out + exact integer upscaling.
     */
    fun drawSkeleton(
        buf: PixelBuffer,
        skel: EvaluatedSkeleton,
        focusJoint: JointId,
        palette: Palette,
        animTimeSec: Float,
        highlightColorSlot: Int = Palettes.ACCENT_FOCUS,
        showFocusCues: Boolean = true,
        ghostSkeleton: EvaluatedSkeleton? = null
    ) {
        val intScale = skel.scale.roundToInt().coerceAtLeast(1)

        // Ghost start-pose afterimage behind main figure
        if (ghostSkeleton != null && showFocusCues) {
            val (gCanvas, gOx, gOy) = buildCharacterSprite(ghostSkeleton, intScale, withOutline = false)
            gCanvas.blitScaled(buf, gOx, gOy, intScale, palette, halftoneGhost = true)
        }

        // Ground contact shadow
        val shadowCx = ((skel.minX + skel.maxX) * 0.5f).roundToInt()
        val shadowRx = max(16f, (skel.maxX - skel.minX) * 0.40f)
        val shadowRy = max(3f, 1.3f * intScale)
        buf.fillEllipse(shadowCx, (skel.maxY - 1f).roundToInt(), shadowRx, shadowRy, palette.colorAt(Palettes.OUTLINE), halftone = true)

        // Main character sprite with crisp sel-out + selective seams
        val (canvas, ox, oy) = buildCharacterSprite(skel, intScale, withOutline = true)
        canvas.blitScaled(buf, ox, oy, intScale, palette, halftoneGhost = false)

        // Comic tension ticks & bold outlined arrows (only in ALERT / ACTIVE)
        if (showFocusCues) {
            val outline = palette.colorAt(Palettes.OUTLINE)
            val focus = skel.joint(focusJoint)
            val accent = palette.colorAt(highlightColorSlot)
            val stepPulse = ((animTimeSec * 2.5f).toInt() and 1) == 0
            drawComicTensionTicks(buf, focus.x, focus.y, skel.scale, accent, outline, stepPulse, focusJoint)

            if (skel.cueArrow != CueArrow.NONE) {
                drawComicArrow(
                    buf = buf,
                    arrow = skel.cueArrow,
                    fx = focus.x.roundToInt(),
                    fy = focus.y.roundToInt(),
                    scale = skel.scale,
                    color = accent,
                    outline = outline,
                    stepOffset = if (stepPulse) 0 else max(3, intScale)
                )
            }
        }
    }

    /**
     * Builds the low-res RPG art-pixel sprite for [skel].
     * Exposed internally for unit tests checking morphological outline generation.
     */
    internal fun buildCharacterSprite(
        skel: EvaluatedSkeleton,
        intScale: Int,
        withOutline: Boolean
    ): Triple<SpriteCanvas, Int, Int> {
        val s = intScale.toFloat()
        val padPx = 6
        val originX = (floor(skel.minX / s).toInt() - padPx) * intScale
        val originY = (floor(skel.minY / s).toInt() - padPx) * intScale
        val canvasW = (ceil((skel.maxX - originX) / s).toInt() + padPx + 2).coerceIn(24, 160)
        val canvasH = (ceil((skel.maxY - originY) / s).toInt() + padPx + 2).coerceIn(24, 160)
        val canvas = SpriteCanvas(canvasW, canvasH)

        fun art(id: JointId): Vec2 {
            val v = skel.joint(id)
            return Vec2((v.x - originX) / s, (v.y - originY) / s)
        }

        val lFoot = Vec2((skel.lFootTip.x - originX) / s, (skel.lFootTip.y - originY) / s)
        val rFoot = Vec2((skel.rFootTip.x - originX) / s, (skel.rFootTip.y - originY) / s)
        val leftIsFar = skel.facing == Facing.SIDE_RIGHT
        val rightIsFar = skel.facing == Facing.SIDE_LEFT

        fun drawArm(shoulderId: JointId, elbowId: JointId, wristId: JointId, partId: Byte, isFar: Boolean) {
            val sh = art(shoulderId)
            val el = art(elbowId)
            val wr = art(wristId)
            val cuff = Vec2(sh.x + (el.x - sh.x) * 0.75f, sh.y + (el.y - sh.y) * 0.75f)
            val sleeveSlot = if (isFar) Palettes.PANTS_FAR else Palettes.SLEEVE_DARK
            val sleeveHi = if (isFar) 0 else Palettes.SLEEVE_HI
            val skinSlot = if (isFar) Palettes.SKIN_FAR else Palettes.SKIN_NEAR
            val skinHi = if (isFar) 0 else Palettes.SKIN_HI
            val skinSh = if (isFar) 0 else Palettes.SKIN_FAR

            // Forearm + hand first, then crisp fitted sleeve cap
            canvas.drawLimbQuad(cuff.x, cuff.y, el.x, el.y, 1.95f, 1.85f, skinSlot, skinHi, skinSh, partId, capStart = false, capEnd = true)
            canvas.drawLimbQuad(el.x, el.y, wr.x, wr.y, 1.85f, 1.55f, skinSlot, skinHi, skinSh, partId, capStart = true, capEnd = true)
            // Crisp hand block
            canvas.fillCircle(wr.x, wr.y, 2.0f, skinSlot, partId)
            if (!isFar) {
                canvas.setPixel((wr.x - 1f).roundToInt(), (wr.y - 1f).roundToInt(), Palettes.SKIN_HI, partId)
            }
            // Fitted short sleeve
            canvas.drawLimbQuad(sh.x, sh.y, cuff.x, cuff.y, 2.45f, 2.15f, sleeveSlot, sleeveHi, 0, partId, capStart = true, capEnd = false)
        }

        fun drawLeg(hipId: JointId, kneeId: JointId, ankleId: JointId, footTip: Vec2, partId: Byte, isFar: Boolean) {
            val hip = art(hipId)
            val knee = art(kneeId)
            val ankle = art(ankleId)
            val pantsSlot = if (isFar) Palettes.PANTS_FAR else Palettes.PANTS_NEAR
            val pantsHi = if (isFar) 0 else Palettes.PANTS_HI
            val pantsSh = if (isFar) 0 else Palettes.PANTS_FAR

            canvas.drawLimbQuad(hip.x, hip.y, knee.x, knee.y, 2.8f, 2.4f, pantsSlot, pantsHi, pantsSh, partId, capStart = true, capEnd = true)
            canvas.drawLimbQuad(knee.x, knee.y, ankle.x, ankle.y, 2.4f, 2.0f, pantsSlot, pantsHi, pantsSh, partId, capStart = true, capEnd = true)

            // Crisp white sock band right above ankle (signature RPG detail from reference!)
            val sockTop = Vec2(ankle.x + (knee.x - ankle.x) * 0.22f, ankle.y + (knee.y - ankle.y) * 0.22f)
            val sockSlot = if (isFar) Palettes.HAIR_MID else Palettes.SOCK_LIGHT
            canvas.drawLimbQuad(sockTop.x, sockTop.y, ankle.x, ankle.y, 2.0f, 1.9f, sockSlot, 0, 0, partId, capStart = false, capEnd = false)

            // Grounded flat sneaker + crisp sole strip
            val minSx = min(ankle.x, footTip.x).roundToInt() - 1
            val maxSx = max(ankle.x, footTip.x).roundToInt() + 1
            val sy = ankle.y.roundToInt()
            canvas.fillRect(minSx, sy - 1, maxSx - minSx + 1, 3, Palettes.SHOE, partId)
            canvas.fillRect(minSx, sy + 2, maxSx - minSx + 1, 1, Palettes.SHOE_SOLE, partId)
        }

        // 1. Far arm
        if (leftIsFar) {
            drawArm(JointId.L_SHOULDER, JointId.L_ELBOW, JointId.L_WRIST, SpriteCanvas.PART_FAR_ARM, isFar = true)
        } else {
            drawArm(JointId.R_SHOULDER, JointId.R_ELBOW, JointId.R_WRIST, SpriteCanvas.PART_FAR_ARM, isFar = rightIsFar)
        }

        // 2. Far leg
        if (leftIsFar) {
            drawLeg(JointId.L_HIP, JointId.L_KNEE, JointId.L_ANKLE, lFoot, SpriteCanvas.PART_FAR_LEG, isFar = true)
        } else {
            drawLeg(JointId.R_HIP, JointId.R_KNEE, JointId.R_ANKLE, rFoot, SpriteCanvas.PART_FAR_LEG, isFar = rightIsFar)
        }

        // 3. Torso: athletic tactical vest/jacket + straight flat hem + joggers pelvis
        val pel = art(JointId.PELVIS)
        val lum = art(JointId.LUMBAR)
        val ch = art(JointId.CHEST)
        val nk = art(JointId.NECK)

        // Straight-sided vest width adapts cleanly to facing
        val chestHalfW = when (skel.facing) {
            Facing.FRONT -> 6.8f
            Facing.THREE_QUARTER -> 5.6f
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> 4.3f
        }
        val waistHalfW = when (skel.facing) {
            Facing.FRONT -> 5.8f
            Facing.THREE_QUARTER -> 4.8f
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> 3.9f
        }

        // Pelvis/hips joggers block (no hanging rounded bottom when seated!)
        canvas.drawLimbQuad(pel.x, pel.y, lum.x, lum.y, waistHalfW, waistHalfW, Palettes.PANTS_NEAR, Palettes.PANTS_HI, Palettes.PANTS_FAR, SpriteCanvas.PART_TORSO, capStart = false, capEnd = false)

        // Athletic jacket extends cleanly to just above hip line (never looks like a crop-top!)
        val hemPos = Vec2(
            lum.x + (pel.x - lum.x) * 0.55f,
            lum.y + (pel.y - lum.y) * 0.55f
        )
        canvas.drawLimbQuad(hemPos.x, hemPos.y, ch.x, ch.y, waistHalfW + 0.3f, chestHalfW, Palettes.TOP_NEAR, Palettes.TOP_HI, Palettes.TOP_FAR, SpriteCanvas.PART_TORSO, capStart = false, capEnd = false)

        // Signature pixel-art vest details: center seam, shoulder yokes, horizontal hem trim
        val midY = ((hemPos.y + ch.y) * 0.5f).roundToInt()
        val hemY = hemPos.y.roundToInt()
        val chY = ch.y.roundToInt()
        val chX = ch.x.roundToInt()
        val hemX0 = (hemPos.x - waistHalfW).roundToInt()
        val hemW = (waistHalfW * 2f).roundToInt()
        canvas.fillRect(hemX0, hemY - 1, hemW, 1, Palettes.TOP_FAR, SpriteCanvas.PART_TORSO)
        // Center zipper/seam stripe + small highlight button ticks
        canvas.fillRect(chX, min(chY, hemY), 1, max(1, kotlin.math.abs(hemY - chY)), Palettes.TOP_FAR, SpriteCanvas.PART_TORSO)
        if (skel.facing == Facing.FRONT || skel.facing == Facing.THREE_QUARTER) {
            canvas.fillRect(chX - (chestHalfW - 1f).roundToInt(), min(chY, hemY), (chestHalfW * 2f - 2f).roundToInt(), 2, Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
            // Subtle vest texture buttons/tabs
            canvas.setPixel(chX - 2, midY - 1, Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
            canvas.setPixel(chX + 2, midY - 1, Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
            canvas.setPixel(chX - 2, midY + 1, Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
            canvas.setPixel(chX + 2, midY + 1, Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
        }

        // Crisp neck joining vest top to head
        canvas.drawLimbQuad(ch.x, ch.y, nk.x, nk.y, 2.2f, 2.0f, Palettes.SKIN_NEAR, Palettes.SKIN_HI, Palettes.SKIN_FAR, SpriteCanvas.PART_TORSO, capStart = false, capEnd = false)

        // 4. Near leg
        if (leftIsFar) {
            drawLeg(JointId.R_HIP, JointId.R_KNEE, JointId.R_ANKLE, rFoot, SpriteCanvas.PART_NEAR_LEG, isFar = false)
        } else {
            drawLeg(JointId.L_HIP, JointId.L_KNEE, JointId.L_ANKLE, lFoot, SpriteCanvas.PART_NEAR_LEG, isFar = false)
        }

        // 5. Handcrafted detailed 22x22 Head Sprite
        val headCenter = art(JointId.HEAD)
        val (headRows, flipHead) = when (skel.facing) {
            Facing.FRONT -> HeadSprites.FRONT to false
            Facing.SIDE_RIGHT -> HeadSprites.SIDE_RIGHT to false
            Facing.SIDE_LEFT -> HeadSprites.SIDE_RIGHT to true
            Facing.THREE_QUARTER -> HeadSprites.THREE_QUARTER to false
        }
        // Normalize angular tilt around upright (handles both +180 and -180!)
        var headTilt = ((skel.headAngleDeg - 180f) + 540f) % 360f - 180f
        headTilt = headTilt.coerceIn(-45f, 45f)
        canvas.stampSprite(
            rows = headRows,
            legend = HeadSprites.LEGEND,
            centerX = headCenter.x,
            centerY = headCenter.y,
            partId = SpriteCanvas.PART_HEAD,
            flipX = flipHead,
            rotateDeg = -headTilt
        )

        // 6. Near arm (drawn over torso with selective internal seam!)
        if (leftIsFar) {
            drawArm(JointId.R_SHOULDER, JointId.R_ELBOW, JointId.R_WRIST, SpriteCanvas.PART_NEAR_ARM, isFar = false)
        } else {
            drawArm(JointId.L_SHOULDER, JointId.L_ELBOW, JointId.L_WRIST, SpriteCanvas.PART_NEAR_ARM, isFar = false)
        }

        if (withOutline) {
            canvas.applyMorphologicalOutline()
        }

        return Triple(canvas, originX, originY)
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
        val outline = palette.colorAt(Palettes.OUTLINE)
        val stepWide = ((animTimeSec * 1.4f).toInt() and 1) == 0
        val pulseR = if (stepWide) 20f else 13f
        buf.drawCircleStroke(cx, cy, 26f, outline)
        buf.drawCircleStroke(cx, cy, 25f, dim)
        buf.drawCircleStroke(cx, cy, pulseR, accent)
        buf.drawCircleFilled(cx, cy, 4.5f, accent)
        BitmapFonts.drawText(buf, "LOOK FAR", cx, cy - 42, accent, scale = 2, align = BitmapFonts.Align.CENTER, outlineColor = outline)
    }

    fun drawBreathBoxOverlay(
        buf: PixelBuffer,
        cx: Int,
        cy: Int,
        cycleProgress: Float,
        subPhase: SubPhase,
        palette: Palette
    ) {
        val half = 44
        val x0 = cx - half
        val y0 = cy - half
        val side = half * 2
        val dim = palette.colorAt(Palettes.BORDER)
        val accent = palette.colorAt(Palettes.ACCENT_RESET)
        val pri = palette.colorAt(Palettes.TEXT_PRI)
        val outline = palette.colorAt(Palettes.OUTLINE)

        buf.fillRect(x0 - 2, y0 - 2, side + 5, side + 5, palette.colorAt(Palettes.CARD_BG))
        buf.strokeRectThick(x0 - 2, y0 - 2, side + 5, side + 5, 2, outline)
        buf.strokeRectThick(x0, y0, side + 1, side + 1, 2, dim)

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
        buf.drawCircleFilled(dotX, dotY, 7.2f, outline)
        buf.drawCircleFilled(dotX, dotY, 5.5f, accent)
        buf.drawCircleFilled(dotX, dotY, 2.2f, pri)

        val word = when (subPhase) {
            SubPhase.INHALE -> "IN"
            SubPhase.EXHALE -> "OUT"
            else -> "HOLD"
        }
        BitmapFonts.drawText(buf, word, cx, cy - 7, accent, scale = 2, align = BitmapFonts.Align.CENTER)
    }

    private fun drawComicTensionTicks(
        buf: PixelBuffer,
        fx: Float,
        fy: Float,
        scale: Float,
        accent: Int,
        outline: Int,
        pulseOut: Boolean,
        focusJoint: JointId
    ) {
        val innerR = (if (pulseOut) 6.2f else 5.0f) * scale
        val outerR = (if (pulseOut) 9.4f else 7.6f) * scale
        val tickW = max(2.2f, 0.7f * scale)
        // Keep the RPG character's face unobstructed when focusing on the chest!
        val angles = if (focusJoint == JointId.CHEST || focusJoint == JointId.NECK) {
            doubleArrayOf(-PI * 0.96, -PI * 0.04)
        } else {
            doubleArrayOf(-PI * 0.82, -PI * 0.50, -PI * 0.18)
        }

        for (ang in angles) {
            val ca = cos(ang).toFloat()
            val sa = sin(ang).toFloat()
            val x0 = fx + ca * innerR
            val y0 = fy + sa * innerR
            val x1 = fx + ca * outerR
            val y1 = fy + sa * outerR
            buf.drawTaperedLimb(x0, y0, tickW * 0.5f + 1.5f, x1, y1, tickW * 0.9f + 1.5f, outline)
            buf.drawTaperedLimb(x0, y0, tickW * 0.45f, x1, y1, tickW * 0.85f, accent)
        }
    }

    private fun drawComicArrow(
        buf: PixelBuffer,
        arrow: CueArrow,
        fx: Int,
        fy: Int,
        scale: Float,
        color: Int,
        outline: Int,
        stepOffset: Int
    ) {
        val len = max(22, (6.0f * scale).roundToInt())
        val shaftW = max(4, (1.2f * scale).roundToInt())
        val headW = max(12, (2.9f * scale).roundToInt())
        val headL = max(10, (2.5f * scale).roundToInt())
        val dist = max(30, (9.5f * scale).roundToInt())

        when (arrow) {
            CueArrow.UP -> {
                val ax = (fx + dist).coerceIn(22, buf.width - 22)
                val cy = (fy - stepOffset).coerceIn(72, buf.height - 170)
                drawBlockArrow(buf, ax, cy + len / 2, ax, cy - len / 2, shaftW, headW, headL, color, outline)
            }
            CueArrow.DOWN -> {
                val ax = (fx + dist).coerceIn(22, buf.width - 22)
                val cy = (fy + stepOffset).coerceIn(72, buf.height - 170)
                drawBlockArrow(buf, ax, cy - len / 2, ax, cy + len / 2, shaftW, headW, headL, color, outline)
            }
            CueArrow.LEFT -> {
                val cx = (fx - dist - stepOffset).coerceIn(32, buf.width - 32)
                val ay = fy.coerceIn(72, buf.height - 170)
                drawBlockArrow(buf, cx + len / 2, ay, cx - len / 2, ay, shaftW, headW, headL, color, outline)
            }
            CueArrow.RIGHT -> {
                val cx = (fx + dist + stepOffset).coerceIn(32, buf.width - 32)
                val ay = fy.coerceIn(72, buf.height - 170)
                drawBlockArrow(buf, cx - len / 2, ay, cx + len / 2, ay, shaftW, headW, headL, color, outline)
            }
            CueArrow.ROTATE_CW, CueArrow.ROTATE_CCW -> {
                val dir = if (arrow == CueArrow.ROTATE_CW) 1.0 else -1.0
                val cx = (fx + dist).coerceIn(34, buf.width - 34)
                val cy = (fy - len / 2).coerceIn(82, buf.height - 176)
                val r = max(14f, 3.6f * scale)
                val startAng = -PI * 0.75 * dir
                val sweep = PI * 1.15 * dir
                val steps = 16
                var pxPrev = (cx + cos(startAng) * r).roundToInt()
                var pyPrev = (cy + sin(startAng) * r).roundToInt()
                for (i in 1..steps) {
                    val a = startAng + sweep * (i.toDouble() / steps)
                    val px = (cx + cos(a) * r).roundToInt()
                    val py = (cy + sin(a) * r).roundToInt()
                    buf.drawThickLine(pxPrev, pyPrev, px, py, shaftW + 3, outline)
                    pxPrev = px
                    pyPrev = py
                }
                pxPrev = (cx + cos(startAng) * r).roundToInt()
                pyPrev = (cy + sin(startAng) * r).roundToInt()
                for (i in 1..steps) {
                    val a = startAng + sweep * (i.toDouble() / steps)
                    val px = (cx + cos(a) * r).roundToInt()
                    val py = (cy + sin(a) * r).roundToInt()
                    buf.drawThickLine(pxPrev, pyPrev, px, py, shaftW, color)
                    pxPrev = px
                    pyPrev = py
                }
                val endA = startAng + sweep
                val tx = (cx + cos(endA) * r).roundToInt()
                val ty = (cy + sin(endA) * r).roundToInt()
                val tanX = (-sin(endA) * dir).toFloat()
                val tanY = (cos(endA) * dir).toFloat()
                drawArrowHead(buf, tx, ty, tanX, tanY, headW, headL, color, outline)
            }
            CueArrow.EXPAND -> {
                val spread = max(24, (7.5f * scale).roundToInt()) + stepOffset
                val ay = fy.coerceIn(76, buf.height - 170)
                drawBlockArrow(buf, fx - spread + len / 2, ay, fx - spread - len / 2, ay, shaftW, headW, headL, color, outline)
                drawBlockArrow(buf, fx + spread - len / 2, ay, fx + spread + len / 2, ay, shaftW, headW, headL, color, outline)
            }
            CueArrow.CONTRACT -> {
                val spread = max(32, (10f * scale).roundToInt()) - stepOffset
                val ay = fy.coerceIn(76, buf.height - 170)
                drawBlockArrow(buf, fx - spread - len / 2, ay, fx - spread + len / 2, ay, shaftW, headW, headL, color, outline)
                drawBlockArrow(buf, fx + spread + len / 2, ay, fx + spread - len / 2, ay, shaftW, headW, headL, color, outline)
            }
            CueArrow.NONE -> Unit
        }
    }

    private fun drawBlockArrow(
        buf: PixelBuffer,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
        shaftW: Int,
        headW: Int,
        headL: Int,
        color: Int,
        outline: Int
    ) {
        val dx = (x1 - x0).toFloat()
        val dy = (y1 - y0).toFloat()
        val d = hypot(dx, dy).coerceAtLeast(1f)
        val ux = dx / d
        val uy = dy / d
        val sx1 = (x1 - ux * headL * 0.65f).roundToInt()
        val sy1 = (y1 - uy * headL * 0.65f).roundToInt()

        buf.drawThickLine(x0, y0, sx1, sy1, shaftW + 4, outline)
        drawArrowHead(buf, x1, y1, ux, uy, headW + 4, headL + 4, outline, outline)
        buf.drawThickLine(x0, y0, sx1, sy1, shaftW, color)
        drawArrowHead(buf, x1, y1, ux, uy, headW, headL, color, outline)
    }

    private fun drawArrowHead(
        buf: PixelBuffer,
        tipX: Int,
        tipY: Int,
        ux: Float,
        uy: Float,
        headW: Int,
        headL: Int,
        color: Int,
        outline: Int
    ) {
        val px = -uy
        val py = ux
        val bx = tipX - ux * headL
        val by = tipY - uy * headL
        val lx = (bx + px * headW * 0.5f).roundToInt()
        val ly = (by + py * headW * 0.5f).roundToInt()
        val rx = (bx - px * headW * 0.5f).roundToInt()
        val ry = (by - py * headW * 0.5f).roundToInt()
        buf.fillTriangle(tipX, tipY, lx, ly, rx, ry, if (color != outline) color else outline)
    }
}
