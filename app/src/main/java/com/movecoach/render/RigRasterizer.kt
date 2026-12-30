package com.movecoach.render

import com.movecoach.core.SubPhase
import com.movecoach.rig.CueArrow
import com.movecoach.rig.EvaluatedSkeleton
import com.movecoach.rig.Facing
import com.movecoach.rig.JointId
import com.movecoach.rig.StageProp
import com.movecoach.rig.Vec2
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * High-resolution RPG / graphic-novel pixel-art rasterizer driven by [SpriteCanvas]
 * and [PixelHeadRenderer].
 *
 * Uses a fixed crisp **`ART_PIXEL_SCALE = 2`** (1 art-pixel = exact 2x2 virtual pixels,
 * matching the `scale = 2` bitmap UI font grid with zero blur and zero integer-step underfill).
 */
object RigRasterizer {

    const val ART_PIXEL_SCALE = 2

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
        val s = scale.coerceAtLeast(1f)
        val ink = max(2, (s * 0.35f).roundToInt())
        val dx = ((if (mirroredRight) -offsetX else offsetX) * s).roundToInt()
        val px = centerX + dx

        when (prop) {
            StageProp.CHAIR -> {
                val seatW = (24f * s).roundToInt()
                val seatH = max(6, (3f * s).roundToInt())
                val seatY = groundY - (14f * s).roundToInt()
                val seatX = px - seatW / 2
                val legW = max(4, (2.2f * s).roundToInt())
                val backW = max(6, (3f * s).roundToInt())
                val backH = (16f * s).roundToInt()

                buf.fillRect(seatX + (2f * s).roundToInt(), seatY + seatH, legW, groundY - seatY - seatH, propDark)
                buf.strokeRectThick(seatX + (2f * s).roundToInt(), seatY + seatH, legW, groundY - seatY - seatH, ink, outline)
                val rLegX = seatX + seatW - legW - (2f * s).roundToInt()
                buf.fillRect(rLegX, seatY + seatH, legW, groundY - seatY - seatH, propDark)
                buf.strokeRectThick(rLegX, seatY + seatH, legW, groundY - seatY - seatH, ink, outline)

                buf.fillRect(seatX + s.roundToInt(), seatY - backH, backW, backH, propMid)
                buf.fillRect(seatX + s.roundToInt(), seatY - backH, max(2, ink), backH, propLight)
                buf.strokeRectThick(seatX + s.roundToInt(), seatY - backH, backW, backH, ink, outline)

                buf.fillRect(seatX, seatY, seatW, seatH, propMid)
                buf.fillRect(seatX, seatY, seatW, max(2, (0.9f * s).roundToInt()), propLight)
                buf.strokeRectThick(seatX, seatY, seatW, seatH, ink, outline)
            }

            StageProp.DESK -> {
                val topW = (26f * s).roundToInt()
                val topH = max(8, (4f * s).roundToInt())
                val topY = groundY - (25f * s).roundToInt()
                val x0 = if (dx >= 0) px - (4f * s).roundToInt() else px - (22f * s).roundToInt()
                val legW = max(6, (3f * s).roundToInt())

                buf.fillRect(x0 + (2f * s).roundToInt(), topY + topH, legW, groundY - topY - topH, propDark)
                buf.strokeRectThick(x0 + (2f * s).roundToInt(), topY + topH, legW, groundY - topY - topH, ink, outline)
                val rLegX = x0 + topW - legW - (2f * s).roundToInt()
                buf.fillRect(rLegX, topY + topH, legW, groundY - topY - topH, propDark)
                buf.strokeRectThick(rLegX, topY + topH, legW, groundY - topY - topH, ink, outline)

                buf.fillRect(x0, topY, topW, topH, propMid)
                buf.fillRect(x0, topY, topW, max(2, (1f * s).roundToInt()), propLight)
                buf.strokeRectThick(x0, topY, topW, topH, ink, outline)
            }

            StageProp.WALL -> {
                val wallW = (8f * s).roundToInt()
                val wallH = (68f * s).roundToInt()
                val x0 = if (dx >= 0) px else px - wallW
                val y0 = (groundY - wallH).coerceAtLeast(52)
                val h = groundY - y0
                buf.fillRect(x0, y0, wallW, h, propDark)
                val bevelX = if (dx >= 0) x0 else x0 + wallW - max(4, s.roundToInt())
                buf.fillRect(bevelX, y0, max(4, s.roundToInt()), h, propLight)
                val stepY = max(24, (10f * s).roundToInt())
                for (ry in y0 + stepY until groundY step stepY) {
                    buf.fillRect(x0 + 2, ry, wallW - 4, max(2, ink), propMid)
                }
                buf.strokeRectThick(x0, y0, wallW, h, ink, outline)
            }

            StageProp.FLOOR_MAT -> {
                val matW = minOf(buf.width - 36, (62f * s).roundToInt())
                val matH = max(6, (2.2f * s).roundToInt())
                val x0 = centerX - matW / 2
                val y0 = groundY - matH + 1
                buf.fillRect(x0, y0, matW, matH, propMid)
                buf.fillRect(x0 + 2, y0 + 1, matW - 4, max(2, matH / 2), palette.colorAt(Palettes.ACCENT_MOVE_DIM))
                buf.strokeRectThick(x0, y0, matW, matH, 2, outline)
            }

            StageProp.NONE, StageProp.EYE_TARGET, StageProp.BREATH_BOX -> Unit
        }
    }

    /**
     * Renders the high-res RPG character (and optional halftone ghost start-pose)
     * at fixed crisp [ART_PIXEL_SCALE] = 2.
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
        if (ghostSkeleton != null && showFocusCues) {
            val (gCanvas, gOx, gOy) = buildCharacterSprite(ghostSkeleton, ART_PIXEL_SCALE, withOutline = false)
            gCanvas.blitScaled(buf, gOx, gOy, ART_PIXEL_SCALE, palette, halftoneGhost = true)
        }

        // Ground contact shadow
        val shadowCx = ((skel.minX + skel.maxX) * 0.5f).roundToInt()
        val shadowRx = max(18f, (skel.maxX - skel.minX) * 0.40f)
        val shadowRy = max(4f, 1.3f * skel.scale)
        buf.fillEllipse(shadowCx, (skel.maxY - 1f).roundToInt(), shadowRx, shadowRy, palette.colorAt(Palettes.OUTLINE), halftone = true)

        val (canvas, ox, oy) = buildCharacterSprite(skel, ART_PIXEL_SCALE, withOutline = true)
        canvas.blitScaled(buf, ox, oy, ART_PIXEL_SCALE, palette, halftoneGhost = false)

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
                    stepOffset = if (stepPulse) 0 else max(3, (skel.scale * 0.9f).roundToInt())
                )
            }
        }
    }

    /**
     * Builds the high-res art-pixel sprite for [skel] at integer blit scale [intScale]
     * (default [ART_PIXEL_SCALE] = 2).
     */
    internal fun buildCharacterSprite(
        skel: EvaluatedSkeleton,
        intScale: Int = ART_PIXEL_SCALE,
        withOutline: Boolean
    ): Triple<SpriteCanvas, Int, Int> {
        val px = intScale.toFloat()
        val u = skel.scale / px // art-pixels per skeleton unit (~2.0..5.75!)
        val padArt = 8
        val originX = (floor(skel.minX / px).toInt() - padArt) * intScale
        val originY = (floor(skel.minY / px).toInt() - padArt) * intScale
        val canvasW = (ceil((skel.maxX - originX) / px).toInt() + padArt + 4).coerceIn(32, 340)
        val canvasH = (ceil((skel.maxY - originY) / px).toInt() + padArt + 4).coerceIn(32, 340)
        val canvas = SpriteCanvas(canvasW, canvasH)

        fun art(id: JointId): Vec2 {
            val v = skel.joint(id)
            return Vec2((v.x - originX) / px, (v.y - originY) / px)
        }

        val lFoot = Vec2((skel.lFootTip.x - originX) / px, (skel.lFootTip.y - originY) / px)
        val rFoot = Vec2((skel.rFootTip.x - originX) / px, (skel.rFootTip.y - originY) / px)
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
            canvas.drawLimbQuad(cuff.x, cuff.y, el.x, el.y, 1.95f * u, 1.85f * u, skinSlot, skinHi, skinSh, partId, capStart = false, capEnd = true)
            canvas.drawLimbQuad(el.x, el.y, wr.x, wr.y, 1.82f * u, 1.48f * u, skinSlot, skinHi, skinSh, partId, capStart = true, capEnd = true)

            // Crisp angular pixel hand (rectangular palm + thumb wedge, no boxing glove!)
            val dx = wr.x - el.x
            val dy = wr.y - el.y
            val len = hypot(dx, dy).coerceAtLeast(0.01f)
            val ux = dx / len
            val uy = dy / len
            val pxn = -uy
            val pyn = ux
            val palmW = 1.48f * u
            val palmL = 1.95f * u
            val tipX = wr.x + ux * palmL
            val tipY = wr.y + uy * palmL
            val baseX = wr.x - ux * (0.45f * u)
            val baseY = wr.y - uy * (0.45f * u)
            canvas.fillQuad(
                baseX + pxn * palmW, baseY + pyn * palmW,
                baseX - pxn * palmW, baseY - pyn * palmW,
                tipX - pxn * (palmW * 0.88f), tipY - pyn * (palmW * 0.88f),
                tipX + pxn * (palmW * 0.88f), tipY + pyn * (palmW * 0.88f),
                skinSlot, partId
            )
            // Angled thumb wedge
            val thumbDir = if (shoulderId == JointId.L_SHOULDER) 1f else -1f
            val tx0 = baseX - pxn * palmW * thumbDir
            val ty0 = baseY - pyn * palmW * thumbDir
            val tx1 = (baseX + tipX) * 0.5f - pxn * (palmW + 0.95f * u) * thumbDir
            val ty1 = (baseY + tipY) * 0.5f - pyn * (palmW + 0.95f * u) * thumbDir
            val tx2 = tipX - pxn * (palmW * 0.65f) * thumbDir
            val ty2 = tipY - pyn * (palmW * 0.65f) * thumbDir
            canvas.fillTriangle(tx0, ty0, tx1, ty1, tx2, ty2, skinSlot, partId)
            if (!isFar) {
                canvas.fillQuad(
                    wr.x + pxn * (palmW * 0.25f), wr.y + pyn * (palmW * 0.25f),
                    wr.x + pxn * (palmW * 0.80f), wr.y + pyn * (palmW * 0.80f),
                    tipX - ux * (0.4f * u) + pxn * (palmW * 0.72f), tipY - uy * (0.4f * u) + pyn * (palmW * 0.72f),
                    tipX - ux * (0.4f * u) + pxn * (palmW * 0.22f), tipY - uy * (0.4f * u) + pyn * (palmW * 0.22f),
                    Palettes.SKIN_HI, partId
                )
            }

            // Fitted short sleeve (no round shoulder-pad dome!) + crisp cuff seam
            val shStart = Vec2(sh.x + (el.x - sh.x) * 0.04f, sh.y + (el.y - sh.y) * 0.04f)
            canvas.drawLimbQuad(shStart.x, shStart.y, cuff.x, cuff.y, 1.98f * u, 1.88f * u, sleeveSlot, sleeveHi, 0, partId, capStart = false, capEnd = false)
            if (!isFar) {
                val nLen = hypot(el.x - sh.x, el.y - sh.y).coerceAtLeast(0.01f)
                val nx = -(el.y - sh.y) / nLen
                val ny = (el.x - sh.x) / nLen
                canvas.drawLimbQuad(
                    cuff.x - nx * 1.85f * u, cuff.y - ny * 1.85f * u,
                    cuff.x + nx * 1.85f * u, cuff.y + ny * 1.85f * u,
                    0.45f, 0.45f, Palettes.OUTLINE, 0, 0, partId, capStart = false, capEnd = false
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

            // Flush straight athletic thigh/calf (no round hip bulge!)
            canvas.drawLimbQuad(hip.x, hip.y, knee.x, knee.y, 2.28f * u, 1.98f * u, pantsSlot, pantsHi, pantsSh, partId, capStart = false, capEnd = true)
            canvas.drawLimbQuad(knee.x, knee.y, ankle.x, ankle.y, 1.96f * u, 1.72f * u, pantsSlot, pantsHi, pantsSh, partId, capStart = true, capEnd = true)

            // Crisp ankle jogger cuff fold
            if (!isFar) {
                canvas.setPixel(knee.x.roundToInt(), knee.y.roundToInt(), Palettes.PANTS_FAR, partId)
                canvas.setPixel(knee.x.roundToInt() + 1, knee.y.roundToInt(), Palettes.PANTS_FAR, partId)
            }

            // Crisp ribbed white sock band
            val sockTop = Vec2(ankle.x + (knee.x - ankle.x) * 0.24f, ankle.y + (knee.y - ankle.y) * 0.24f)
            val sockSlot = if (isFar) Palettes.HAIR_MID else Palettes.SOCK_LIGHT
            canvas.drawLimbQuad(sockTop.x, sockTop.y, ankle.x, ankle.y, 1.92f * u, 1.85f * u, sockSlot, 0, if (isFar) 0 else Palettes.HAIR_MID, partId, capStart = false, capEnd = false)

            // High-detail flat grounded sneaker (dark upper + toe cap + lace ticks + rubber sole)
            val minSx = min(ankle.x, footTip.x).roundToInt() - (1.0f * u).roundToInt()
            val maxSx = max(ankle.x, footTip.x).roundToInt() + (1.0f * u).roundToInt()
            val shoeTop = (ankle.y - 1.3f * u).roundToInt()
            val shoeH = max(3, (2.7f * u).roundToInt())
            val soleH = max(2, (0.95f * u).roundToInt())
            val shoeW = max(5, maxSx - minSx + 1)

            canvas.fillRect(minSx, shoeTop, shoeW, shoeH, Palettes.SHOE, partId)
            // Toe cap panel pointing toward footTip
            val toeW = max(2, (shoeW * 0.34f).roundToInt())
            val toeX = if (footTip.x >= ankle.x) minSx + shoeW - toeW else minSx
            canvas.fillRect(toeX, shoeTop + max(1, shoeH / 3), toeW, shoeH - max(1, shoeH / 3), Palettes.PROP_MID, partId)
            // Tiny crisp lace ticks
            val laceX = (minSx + shoeW * 0.48f).roundToInt()
            canvas.fillRect(laceX, shoeTop, max(1, (0.6f * u).roundToInt()), max(1, shoeH / 2), Palettes.SOCK_LIGHT, partId)
            canvas.fillRect(minSx, shoeTop + shoeH, shoeW, soleH, Palettes.SHOE_SOLE, partId)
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

        // 3. Torso: athletic tactical jacket extending cleanly to hip line + joggers pelvis
        val pel = art(JointId.PELVIS)
        val lum = art(JointId.LUMBAR)
        val ch = art(JointId.CHEST)
        val nk = art(JointId.NECK)

        val chestHalfW = when (skel.facing) {
            Facing.FRONT -> 6.8f
            Facing.THREE_QUARTER -> 5.6f
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> 4.3f
        } * u
        val waistHalfW = when (skel.facing) {
            Facing.FRONT -> 5.8f
            Facing.THREE_QUARTER -> 4.8f
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> 3.9f
        } * u

        // Straight athletic pelvis block flush with jacket hem & upper thighs
        val hipBlockW = when (skel.facing) {
            Facing.FRONT -> 5.9f
            Facing.THREE_QUARTER -> 4.6f
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> 3.6f
        } * u
        canvas.drawLimbQuad(pel.x, pel.y, lum.x, lum.y, hipBlockW, waistHalfW, Palettes.PANTS_NEAR, Palettes.PANTS_HI, Palettes.PANTS_FAR, SpriteCanvas.PART_TORSO, capStart = false, capEnd = false)

        // Athletic jacket down to hip line
        val hemPos = Vec2(
            lum.x + (pel.x - lum.x) * 0.55f,
            lum.y + (pel.y - lum.y) * 0.55f
        )
        canvas.drawLimbQuad(hemPos.x, hemPos.y, ch.x, ch.y, waistHalfW + 0.2f * u, chestHalfW, Palettes.TOP_NEAR, Palettes.TOP_HI, Palettes.TOP_FAR, SpriteCanvas.PART_TORSO, capStart = false, capEnd = false)

        // Sloping trapezius / shoulder yoke joining neck cleanly into torso (axis-aligned, upright only!)
        val torsoDx = ch.x - lum.x
        val torsoDy = ch.y - lum.y
        val isMostlyUpright = abs(torsoDx) < abs(torsoDy) * 0.25f
        if ((skel.facing == Facing.FRONT || skel.facing == Facing.THREE_QUARTER) && isMostlyUpright) {
            val lSh = art(JointId.L_SHOULDER)
            val rSh = art(JointId.R_SHOULDER)
            canvas.fillQuad(
                ch.x - 2.3f * u, ch.y - 1.1f * u,
                ch.x + 2.3f * u, ch.y - 1.1f * u,
                rSh.x - 0.6f * u, rSh.y + 0.1f * u,
                lSh.x + 0.6f * u, lSh.y + 0.1f * u,
                Palettes.TOP_HI, SpriteCanvas.PART_TORSO
            )
        }

        // High-detail jacket tailoring: collar lapels, shoulder yokes, pockets, zipper & hem
        val hemY = hemPos.y.roundToInt()
        val chY = ch.y.roundToInt()
        val chX = ch.x.roundToInt()
        val midY = ((hemPos.y + ch.y) * 0.48f).roundToInt()
        val hemX0 = (hemPos.x - waistHalfW).roundToInt()
        val hemW = (waistHalfW * 2f).roundToInt()
        val topY = min(chY, hemY)
        val botY = max(chY, hemY)
        val tH = max(2, botY - topY)

        // Horizontal jacket hem trim
        canvas.fillRect(hemX0, hemY - max(1, (0.6f * u).roundToInt()), hemW, max(2, (0.9f * u).roundToInt()), Palettes.TOP_FAR, SpriteCanvas.PART_TORSO)
        // Center zipper placket
        val zipW = max(1, (0.6f * u).roundToInt())
        canvas.fillRect(chX - zipW / 2, topY, zipW, tH, Palettes.TOP_FAR, SpriteCanvas.PART_TORSO)

        if (skel.facing == Facing.FRONT || skel.facing == Facing.THREE_QUARTER) {
            // Shoulder yoke highlight strip
            canvas.fillRect(chX - (chestHalfW - 0.6f * u).roundToInt(), topY, ((chestHalfW - 0.6f * u) * 2f).roundToInt(), max(2, (1.4f * u).roundToInt()), Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
            // Two crisp chest pocket flaps + snap buttons
            val pW = max(3, (2.6f * u).roundToInt())
            val pH = max(2, (1.8f * u).roundToInt())
            val pGap = max(2, (1.1f * u).roundToInt())
            for (side in intArrayOf(-1, 1)) {
                val px0 = if (side < 0) chX - pGap - pW else chX + pGap
                canvas.fillRect(px0, midY - pH / 2, pW, pH, Palettes.TOP_FAR, SpriteCanvas.PART_TORSO)
                canvas.fillRect(px0, midY - pH / 2, pW, max(1, pH / 3), Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
                canvas.fillRect(px0 + pW / 2, midY, max(1, (0.5f * u).roundToInt()), max(1, (0.5f * u).roundToInt()), Palettes.SOCK_LIGHT, SpriteCanvas.PART_TORSO)
            }
            // Folded collar notch
            canvas.fillRect(chX - (1.8f * u).roundToInt(), topY - max(1, (0.4f * u).roundToInt()), (3.6f * u).roundToInt(), max(2, (1.1f * u).roundToInt()), Palettes.TOP_FAR, SpriteCanvas.PART_TORSO)
        } else {
            // Side profile jacket pocket tick
            val pX = (chX + (if (skel.facing == Facing.SIDE_RIGHT) 0.8f else -2.6f) * u).roundToInt()
            canvas.fillRect(pX, midY, max(2, (2.0f * u).roundToInt()), max(1, (0.7f * u).roundToInt()), Palettes.TOP_HI, SpriteCanvas.PART_TORSO)
        }

        // Crisp neck joining jacket collar to head
        canvas.drawLimbQuad(ch.x, ch.y, nk.x, nk.y, 2.25f * u, 2.0f * u, Palettes.SKIN_NEAR, Palettes.SKIN_HI, Palettes.SKIN_FAR, SpriteCanvas.PART_TORSO, capStart = false, capEnd = false)

        // 4. Near leg
        if (leftIsFar) {
            drawLeg(JointId.R_HIP, JointId.R_KNEE, JointId.R_ANKLE, rFoot, SpriteCanvas.PART_NEAR_LEG, isFar = false)
        } else {
            drawLeg(JointId.L_HIP, JointId.L_KNEE, JointId.L_ANKLE, lFoot, SpriteCanvas.PART_NEAR_LEG, isFar = false)
        }

        // 5. High-resolution native art-pixel head
        val headCenter = art(JointId.HEAD)
        val headRadiusArt = skel.headRadius / px
        var headTilt = ((skel.headAngleDeg - 180f) + 540f) % 360f - 180f
        headTilt = headTilt.coerceIn(-45f, 45f)
        PixelHeadRenderer.drawHead(
            canvas = canvas,
            cx = headCenter.x,
            cy = headCenter.y,
            headRadiusArt = headRadiusArt,
            facing = skel.facing,
            headTiltDeg = headTilt,
            partId = SpriteCanvas.PART_HEAD
        )

        // 6. Near arm (drawn over torso with crisp selective internal seam!)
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
