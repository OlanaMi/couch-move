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
 * Handcrafted mid-high-res RPG pixel-art rasterizer driven by [SpriteCanvas]
 * and exact 1:1 `28x28` [HeadSprites].
 *
 * Uses exact integer upscaling (`intScale in 2..6`, zero mixels, zero blur),
 * material-aware sel-out outlines, spine-oriented jacket tailoring, closed
 * shoulder sockets, compact natural pixel fists, and flush hips.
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
        val ink = max(2, s / 2)
        val dx = ((if (mirroredRight) -offsetX else offsetX) * s).roundToInt()
        val px = centerX + dx

        when (prop) {
            StageProp.CHAIR, StageProp.EYE_TARGET, StageProp.BREATH_BOX -> {
                val seatW = 34 * s
                val seatH = 4 * s
                val seatY = groundY - 20 * s
                val seatX = px - seatW / 2
                val legW = 3 * s
                val backW = 4 * s
                val backH = 22 * s

                buf.fillRect(seatX + 3 * s, seatY + seatH, legW, groundY - seatY - seatH, propDark)
                buf.strokeRectThick(seatX + 3 * s, seatY + seatH, legW, groundY - seatY - seatH, ink, outline)
                val rLegX = seatX + seatW - legW - 3 * s
                buf.fillRect(rLegX, seatY + seatH, legW, groundY - seatY - seatH, propDark)
                buf.strokeRectThick(rLegX, seatY + seatH, legW, groundY - seatY - seatH, ink, outline)

                buf.fillRect(seatX + s, seatY - backH, backW, backH, propMid)
                buf.fillRect(seatX + s, seatY - backH, max(2, ink), backH, propLight)
                buf.strokeRectThick(seatX + s, seatY - backH, backW, backH, ink, outline)

                buf.fillRect(seatX, seatY, seatW, seatH, propMid)
                buf.fillRect(seatX, seatY, seatW, max(2, s), propLight)
                buf.strokeRectThick(seatX, seatY, seatW, seatH, ink, outline)
            }

            StageProp.DESK -> {
                val topW = 36 * s
                val topH = 5 * s
                val topY = groundY - 35 * s
                val x0 = if (dx >= 0) px - 6 * s else px - 30 * s
                val legW = 4 * s

                buf.fillRect(x0 + 3 * s, topY + topH, legW, groundY - topY - topH, propDark)
                buf.strokeRectThick(x0 + 3 * s, topY + topH, legW, groundY - topY - topH, ink, outline)
                val rLegX = x0 + topW - legW - 3 * s
                buf.fillRect(rLegX, topY + topH, legW, groundY - topY - topH, propDark)
                buf.strokeRectThick(rLegX, topY + topH, legW, groundY - topY - topH, ink, outline)

                buf.fillRect(x0, topY, topW, topH, propMid)
                buf.fillRect(x0, topY, topW, max(2, s), propLight)
                buf.strokeRectThick(x0, topY, topW, topH, ink, outline)
            }

            StageProp.WALL -> {
                val wallW = 11 * s
                val wallH = 92 * s
                val x0 = if (dx >= 0) px else px - wallW
                val y0 = (groundY - wallH).coerceAtLeast(52)
                val h = groundY - y0
                buf.fillRect(x0, y0, wallW, h, propDark)
                val bevelX = if (dx >= 0) x0 else x0 + wallW - s
                buf.fillRect(bevelX, y0, s, h, propLight)
                for (ry in y0 + 14 * s until groundY step 14 * s) {
                    buf.fillRect(x0 + 2, ry, wallW - 4, max(2, ink), propMid)
                }
                buf.strokeRectThick(x0, y0, wallW, h, ink, outline)
            }

            StageProp.FLOOR_MAT -> {
                val panelLeft = CoachRenderer.PANEL_MARGIN_X + 8
                val panelRight = buf.width - CoachRenderer.PANEL_MARGIN_X - 8
                val matW = minOf(panelRight - panelLeft, 96 * s)
                val matH = max(6, 3 * s)
                val x0 = (buf.width / 2 - matW / 2).coerceIn(panelLeft, panelRight - matW)
                val y0 = groundY - matH + 1
                buf.fillRect(x0, y0, matW, matH, propMid)
                buf.fillRect(x0 + 2, y0 + 1, matW - 4, max(2, matH / 2), palette.colorAt(Palettes.ACCENT_MOVE_DIM))
                buf.strokeRectThick(x0, y0, matW, matH, 2, outline)
            }

            StageProp.NONE -> Unit
        }
    }

    /**
     * Renders the RPG character (and optional halftone ghost start-pose) using
     * exact integer art-pixel scaling (`intScale in 2..6`, zero mixels).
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

        if (ghostSkeleton != null && showFocusCues) {
            val (gCanvas, gOx, gOy) = buildCharacterSprite(ghostSkeleton, intScale, withOutline = false)
            gCanvas.blitScaled(buf, gOx, gOy, intScale, palette, halftoneGhost = true)
        }

        // Ground contact shadow
        val shadowCx = ((skel.minX + skel.maxX) * 0.5f).roundToInt()
        val shadowRx = max(18f, (skel.maxX - skel.minX) * 0.40f)
        val shadowRy = max(4f, 1.4f * intScale)
        buf.fillEllipse(shadowCx, (skel.maxY - 1f).roundToInt(), shadowRx, shadowRy, palette.colorAt(Palettes.OUTLINE), halftone = true)

        val (canvas, ox, oy) = buildCharacterSprite(skel, intScale, withOutline = true)
        canvas.blitScaled(buf, ox, oy, intScale, palette, halftoneGhost = false)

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

    internal fun buildCharacterSprite(
        skel: EvaluatedSkeleton,
        intScale: Int,
        withOutline: Boolean
    ): Triple<SpriteCanvas, Int, Int> {
        val s = intScale.toFloat()
        val padPx = 8
        val originX = (floor(skel.minX / s).toInt() - padPx) * intScale
        val originY = (floor(skel.minY / s).toInt() - padPx) * intScale
        val canvasW = (ceil((skel.maxX - originX) / s).toInt() + padArtPad(padPx)).coerceIn(32, 220)
        val canvasH = (ceil((skel.maxY - originY) / s).toInt() + padArtPad(padPx)).coerceIn(32, 220)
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
            val cuff = Vec2(sh.x + (el.x - sh.x) * 0.72f, sh.y + (el.y - sh.y) * 0.72f)
            val sleeveSlot = if (isFar) Palettes.PANTS_FAR else Palettes.SLEEVE_DARK
            val sleeveHi = if (isFar) 0 else Palettes.SLEEVE_HI
            val skinSlot = if (isFar) Palettes.SKIN_FAR else Palettes.SKIN_NEAR
            val skinHi = if (isFar) 0 else Palettes.SKIN_HI
            val skinSh = if (isFar) 0 else Palettes.SKIN_FAR

            // Forearm
            canvas.drawLimbQuad(cuff.x, cuff.y, el.x, el.y, 2.5f, 2.4f, skinSlot, skinHi, skinSh, partId, capStart = false, capEnd = true)
            canvas.drawLimbQuad(el.x, el.y, wr.x, wr.y, 2.35f, 1.95f, skinSlot, skinHi, skinSh, partId, capStart = true, capEnd = true)

            // Compact natural pixel fist (ZERO sticking-out claw thumb!)
            val fdx = wr.x - el.x
            val fdy = wr.y - el.y
            val flen = hypot(fdx, fdy).coerceAtLeast(0.01f)
            val ux = fdx / flen
            val uy = fdy / flen
            val handCx = wr.x + ux * 1.1f
            val handCy = wr.y + uy * 1.1f
            canvas.drawOrientedRect(handCx, handCy, ux, uy, halfW = 2.0f, halfH = 1.95f, slot = skinSlot, partId = partId)
            if (!isFar) {
                canvas.drawOrientedRect(handCx - uy * 0.7f, handCy + ux * 0.7f, ux, uy, halfW = 0.65f, halfH = 0.9f, slot = Palettes.SKIN_HI, partId = partId)
            }

            // Fitted short sleeve tucked cleanly onto the shoulder socket (no pad dome, no bare gap!)
            val shPull = if (skel.facing == Facing.SIDE_RIGHT || skel.facing == Facing.SIDE_LEFT) {
                Vec2(sh.x, sh.y)
            } else {
                Vec2(sh.x + (el.x - sh.x) * 0.04f, sh.y + (el.y - sh.y) * 0.04f)
            }
            canvas.drawLimbQuad(shPull.x, shPull.y, cuff.x, cuff.y, 2.65f, 2.45f, sleeveSlot, sleeveHi, 0, partId, capStart = skel.facing == Facing.SIDE_RIGHT || skel.facing == Facing.SIDE_LEFT, capEnd = false)
            if (!isFar) {
                val slen = hypot(el.x - sh.x, el.y - sh.y).coerceAtLeast(0.01f)
                val nx = -(el.y - sh.y) / slen
                val ny = (el.x - sh.x) / slen
                canvas.drawLimbQuad(
                    cuff.x - nx * 2.35f, cuff.y - ny * 2.35f,
                    cuff.x + nx * 2.35f, cuff.y + ny * 2.35f,
                    0.5f, 0.5f, Palettes.OUTLINE, 0, 0, partId, capStart = false, capEnd = false
                )
            }
        }

        fun drawLeg(hipId: JointId, kneeId: JointId, ankleId: JointId, footTip: Vec2, partId: Byte, isFar: Boolean) {
            val hip = art(hipId)
            val knee = art(kneeId)
            val ankle = art(ankleId)
            val pantsSlot = if (isFar) Palettes.PANTS_FAR else Palettes.PANTS_NEAR
            val pantsHi = if (isFar) 0 else Palettes.PANTS_HI
            val pantsSh = if (isFar) 0 else Palettes.PANTS_FAR

            // Flush straight athletic thigh & calf (zero pear-shaped hip bulge!)
            canvas.drawLimbQuad(hip.x, hip.y, knee.x, knee.y, 3.55f, 3.15f, pantsSlot, pantsHi, pantsSh, partId, capStart = false, capEnd = true)
            canvas.drawLimbQuad(knee.x, knee.y, ankle.x, ankle.y, 3.10f, 2.70f, pantsSlot, pantsHi, pantsSh, partId, capStart = true, capEnd = true)

            // Crisp ribbed white sock band
            val sockTop = Vec2(ankle.x + (knee.x - ankle.x) * 0.24f, ankle.y + (knee.y - ankle.y) * 0.24f)
            val sockSlot = if (isFar) Palettes.HAIR_MID else Palettes.SOCK_LIGHT
            canvas.drawLimbQuad(sockTop.x, sockTop.y, ankle.x, ankle.y, 2.65f, 2.60f, sockSlot, 0, if (isFar) 0 else Palettes.HAIR_MID, partId, capStart = false, capEnd = false)

            // Clean flat grounded sneaker + toe cap + sole strip
            val minSx = min(ankle.x, footTip.x).roundToInt() - 1
            val maxSx = max(ankle.x, footTip.x).roundToInt() + 1
            val shoeTop = ankle.y.roundToInt() - 2
            val shoeW = max(6, maxSx - minSx + 1)
            canvas.fillRect(minSx, shoeTop, shoeW, 4, Palettes.SHOE, partId)
            val toeW = max(2, (shoeW * 0.34f).roundToInt())
            val toeX = if (footTip.x >= ankle.x) minSx + shoeW - toeW else minSx
            canvas.fillRect(toeX, shoeTop + 1, toeW, 3, Palettes.PROP_MID, partId)
            canvas.fillRect(minSx + shoeW / 2, shoeTop, 1, 2, Palettes.SOCK_LIGHT, partId)
            canvas.fillRect(minSx, shoeTop + 4, shoeW, 1, Palettes.SHOE_SOLE, partId)
        }

        // 1. Far arm (FRONT draws both arms cleanly in front of the torso)
        if (skel.facing != Facing.FRONT) {
            if (leftIsFar) {
                drawArm(JointId.L_SHOULDER, JointId.L_ELBOW, JointId.L_WRIST, SpriteCanvas.PART_FAR_ARM, isFar = true)
            } else {
                drawArm(JointId.R_SHOULDER, JointId.R_ELBOW, JointId.R_WRIST, SpriteCanvas.PART_FAR_ARM, isFar = rightIsFar)
            }
        }

        // 2. Far leg
        if (leftIsFar) {
            drawLeg(JointId.L_HIP, JointId.L_KNEE, JointId.L_ANKLE, lFoot, SpriteCanvas.PART_FAR_LEG, isFar = true)
        } else {
            drawLeg(JointId.R_HIP, JointId.R_KNEE, JointId.R_ANKLE, rFoot, SpriteCanvas.PART_FAR_LEG, isFar = rightIsFar)
        }

        // 3. Torso: athletic tactical jacket + flush joggers pelvis (100% spine-oriented!)
        val pel = art(JointId.PELVIS)
        val lum = art(JointId.LUMBAR)
        val ch = art(JointId.CHEST)
        val nk = art(JointId.NECK)

        val chestHalfW = when (skel.facing) {
            Facing.FRONT -> 9.0f
            Facing.THREE_QUARTER -> 7.4f
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> 5.6f
        }
        val waistHalfW = when (skel.facing) {
            Facing.FRONT -> 7.9f
            Facing.THREE_QUARTER -> 6.4f
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> 5.1f
        }
        val hipBlockW = when (skel.facing) {
            Facing.FRONT -> 8.0f
            Facing.THREE_QUARTER -> 6.3f
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> 4.9f
        }

        // Pelvis/hips joggers block flush with jacket hem & upper thighs
        canvas.drawLimbQuad(pel.x, pel.y, lum.x, lum.y, hipBlockW, waistHalfW, Palettes.PANTS_NEAR, Palettes.PANTS_HI, Palettes.PANTS_FAR, SpriteCanvas.PART_TORSO, capStart = false, capEnd = false)

        // Athletic jacket extending cleanly to hip line
        val hemPos = Vec2(
            lum.x + (pel.x - lum.x) * 0.55f,
            lum.y + (pel.y - lum.y) * 0.55f
        )
        canvas.drawLimbQuad(hemPos.x, hemPos.y, ch.x, ch.y, waistHalfW + 0.25f, chestHalfW, Palettes.TOP_NEAR, Palettes.TOP_HI, Palettes.TOP_FAR, SpriteCanvas.PART_TORSO, capStart = false, capEnd = false)

        // Spine-oriented jacket tailoring (rotates cleanly with spine on EVERY leaning pose!)
        val tDx = ch.x - hemPos.x
        val tDy = ch.y - hemPos.y
        val tLen = hypot(tDx, tDy).coerceAtLeast(0.01f)
        val tUx = tDx / tLen
        val tUy = tDy / tLen
        val tPx = -tUy
        val tPy = tUx

        // Oriented horizontal hem trim
        canvas.drawOrientedRect(hemPos.x + tUx * 0.7f, hemPos.y + tUy * 0.7f, tUx, tUy, waistHalfW + 0.2f, 0.85f, Palettes.TOP_FAR, SpriteCanvas.PART_TORSO)
        // Oriented center zipper placket
        val midTorsoX = (hemPos.x + ch.x) * 0.5f
        val midTorsoY = (hemPos.y + ch.y) * 0.5f
        canvas.drawOrientedRect(midTorsoX, midTorsoY, tUx, tUy, 0.55f, tLen * 0.48f, Palettes.TOP_FAR, SpriteCanvas.PART_TORSO)

        if (skel.facing == Facing.FRONT || skel.facing == Facing.THREE_QUARTER) {
            // Oriented shoulder yoke strip
            canvas.drawOrientedRect(ch.x - tUx * 0.8f, ch.y - tUy * 0.8f, tUx, tUy, chestHalfW - 0.5f, 1.15f, Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
            // Two oriented chest pocket flaps + snap buttons
            for (side in intArrayOf(-1, 1)) {
                val pCx = midTorsoX + tPx * (side * 3.4f) + tUx * 0.8f
                val pCy = midTorsoY + tPy * (side * 3.4f) + tUy * 0.8f
                canvas.drawOrientedRect(pCx, pCy, tUx, tUy, 2.0f, 1.35f, Palettes.TOP_FAR, SpriteCanvas.PART_TORSO)
                canvas.drawOrientedRect(pCx + tUx * 0.8f, pCy + tUy * 0.8f, tUx, tUy, 2.0f, 0.45f, Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
                canvas.setPixel(pCx.roundToInt(), pCy.roundToInt(), Palettes.SOCK_LIGHT, SpriteCanvas.PART_TORSO)
            }
            // Oriented collar notch
            canvas.drawOrientedRect(ch.x + tUx * 0.3f, ch.y + tUy * 0.3f, tUx, tUy, 2.4f, 0.9f, Palettes.TOP_FAR, SpriteCanvas.PART_TORSO)
        } else {
            // Side profile jacket pocket & closed shoulder seam behind arm socket (zero bare gap!)
            val sidePocketX = midTorsoX + tPx * (if (skel.facing == Facing.SIDE_RIGHT) 1.6f else -1.6f)
            val sidePocketY = midTorsoY + tPy * (if (skel.facing == Facing.SIDE_RIGHT) 1.6f else -1.6f)
            canvas.drawOrientedRect(sidePocketX, sidePocketY, tUx, tUy, 1.8f, 0.7f, Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
            // Closed dark shoulder yoke cap eliminating any bare neck/shoulder gap in side leaning poses!
            canvas.drawOrientedRect(ch.x - tUx * 0.6f, ch.y - tUy * 0.6f, tUx, tUy, chestHalfW * 0.72f, 2.0f, Palettes.SLEEVE_DARK, SpriteCanvas.PART_TORSO)
        }

        // Crisp neck joining jacket collar to head
        canvas.drawLimbQuad(ch.x, ch.y, nk.x, nk.y, 2.8f, 2.5f, Palettes.SKIN_NEAR, Palettes.SKIN_HI, Palettes.SKIN_FAR, SpriteCanvas.PART_TORSO, capStart = false, capEnd = false)

        // 4. Near leg
        if (leftIsFar) {
            drawLeg(JointId.R_HIP, JointId.R_KNEE, JointId.R_ANKLE, rFoot, SpriteCanvas.PART_NEAR_LEG, isFar = false)
        } else {
            drawLeg(JointId.L_HIP, JointId.L_KNEE, JointId.L_ANKLE, lFoot, SpriteCanvas.PART_NEAR_LEG, isFar = false)
        }

        // 5. Handcrafted 28x28 ASCII Head Sprite (exact 1:1 art-pixels, zero mixels!)
        val headCenter = art(JointId.HEAD)
        val (headRows, flipHead) = when (skel.facing) {
            Facing.FRONT -> HeadSprites.FRONT to false
            Facing.SIDE_RIGHT -> HeadSprites.SIDE_RIGHT to false
            Facing.SIDE_LEFT -> HeadSprites.SIDE_RIGHT to true
            Facing.THREE_QUARTER -> HeadSprites.THREE_QUARTER to false
        }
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

        // 6. Near arm (drawn ON TOP of torso with crisp selective internal seam!)
        if (skel.facing == Facing.FRONT) {
            drawArm(JointId.R_SHOULDER, JointId.R_ELBOW, JointId.R_WRIST, SpriteCanvas.PART_NEAR_ARM, isFar = false)
            drawArm(JointId.L_SHOULDER, JointId.L_ELBOW, JointId.L_WRIST, SpriteCanvas.PART_NEAR_ARM, isFar = false)
        } else if (leftIsFar) {
            drawArm(JointId.R_SHOULDER, JointId.R_ELBOW, JointId.R_WRIST, SpriteCanvas.PART_NEAR_ARM, isFar = false)
        } else {
            drawArm(JointId.L_SHOULDER, JointId.L_ELBOW, JointId.L_WRIST, SpriteCanvas.PART_NEAR_ARM, isFar = false)
        }

        if (withOutline) {
            canvas.applyMorphologicalOutline()
        }

        return Triple(canvas, originX, originY)
    }

    private fun padArtPad(padPx: Int): Int = padPx + 4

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
        val innerR = (if (pulseOut) 8.4f else 6.8f) * scale
        val outerR = (if (pulseOut) 12.6f else 10.2f) * scale
        val tickW = max(2.2f, 0.9f * scale)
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
        val len = max(22, (8.0f * scale).roundToInt())
        val shaftW = max(4, (1.6f * scale).roundToInt())
        val headW = max(12, (3.8f * scale).roundToInt())
        val headL = max(10, (3.2f * scale).roundToInt())
        val dist = max(30, (13.0f * scale).roundToInt())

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
                val r = max(14f, 4.6f * scale)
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
                val spread = max(24, (10f * scale).roundToInt()) + stepOffset
                val ay = fy.coerceIn(76, buf.height - 170)
                drawBlockArrow(buf, fx - spread + len / 2, ay, fx - spread - len / 2, ay, shaftW, headW, headL, color, outline)
                drawBlockArrow(buf, fx + spread - len / 2, ay, fx + spread + len / 2, ay, shaftW, headW, headL, color, outline)
            }
            CueArrow.CONTRACT -> {
                val spread = max(32, (13f * scale).roundToInt()) - stepOffset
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
