package com.movecoach.render

import com.movecoach.core.SubPhase
import com.movecoach.rig.CueArrow
import com.movecoach.rig.EvaluatedSkeleton
import com.movecoach.rig.Facing
import com.movecoach.rig.JointId
import com.movecoach.rig.StageProp
import com.movecoach.rig.Vec2
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Graphic-novel / instructional-comic pixel-art rasterizer.
 *
 * Uses per-part scaled ink outlines, linearly tapered limbs, 2-tone cel highlights,
 * halftone ghost start-pose silhouettes, 3-tick comic tension cues, and bold
 * ink-outlined block arrows.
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
        val ink = max(2, (scale * 0.55f).roundToInt())
        val dx = ((if (mirroredRight) -offsetX else offsetX) * scale).roundToInt()
        val px = centerX + dx

        when (prop) {
            StageProp.CHAIR -> {
                val seatW = (28f * scale).roundToInt()
                val seatH = max(4, (3.2f * scale).roundToInt())
                val seatY = groundY - (22f * scale).roundToInt()
                val seatX = px - seatW / 2
                val legW = max(3, (2.6f * scale).roundToInt())
                val backW = max(4, (3.6f * scale).roundToInt())
                val backH = (24f * scale).roundToInt()

                // Legs
                buf.fillRect(seatX + (2 * scale).roundToInt(), seatY + seatH, legW, groundY - seatY - seatH, propDark)
                buf.strokeRectThick(seatX + (2 * scale).roundToInt(), seatY + seatH, legW, groundY - seatY - seatH, max(1, ink - 1), outline)
                val rLegX = seatX + seatW - legW - (2 * scale).roundToInt()
                buf.fillRect(rLegX, seatY + seatH, legW, groundY - seatY - seatH, propDark)
                buf.strokeRectThick(rLegX, seatY + seatH, legW, groundY - seatY - seatH, max(1, ink - 1), outline)

                // Backrest
                buf.fillRect(seatX + (1 * scale).roundToInt(), seatY - backH, backW, backH, propMid)
                buf.fillRect(seatX + (1 * scale).roundToInt(), seatY - backH, max(1, backW / 3), backH, propLight)
                buf.strokeRectThick(seatX + (1 * scale).roundToInt(), seatY - backH, backW, backH, max(1, ink - 1), outline)

                // Seat
                buf.fillRect(seatX, seatY, seatW, seatH, propMid)
                buf.fillRect(seatX, seatY, seatW, max(2, seatH / 3), propLight)
                buf.strokeRectThick(seatX, seatY, seatW, seatH, max(1, ink - 1), outline)
            }

            StageProp.DESK -> {
                val topW = (32f * scale).roundToInt()
                val topH = max(6, (4.2f * scale).roundToInt())
                val topY = groundY - (40f * scale).roundToInt()
                val x0 = if (dx >= 0) px - (4f * scale).roundToInt() else px - (28f * scale).roundToInt()
                val legW = max(4, (3.2f * scale).roundToInt())

                buf.fillRect(x0 + (3 * scale).roundToInt(), topY + topH, legW, groundY - topY - topH, propDark)
                buf.strokeRectThick(x0 + (3 * scale).roundToInt(), topY + topH, legW, groundY - topY - topH, max(1, ink - 1), outline)
                val rLegX = x0 + topW - legW - (3 * scale).roundToInt()
                buf.fillRect(rLegX, topY + topH, legW, groundY - topY - topH, propDark)
                buf.strokeRectThick(rLegX, topY + topH, legW, groundY - topY - topH, max(1, ink - 1), outline)

                buf.fillRect(x0, topY, topW, topH, propMid)
                buf.fillRect(x0, topY, topW, max(2, topH / 3), propLight)
                buf.strokeRectThick(x0, topY, topW, topH, max(1, ink - 1), outline)
            }

            StageProp.WALL -> {
                val wallW = max(12, (8.5f * scale).roundToInt())
                val wallH = (98f * scale).roundToInt()
                val x0 = if (dx >= 0) px else px - wallW
                val y0 = (groundY - wallH).coerceAtLeast(52)
                val h = groundY - y0
                buf.fillRect(x0, y0, wallW, h, propDark)
                // Edge bevel + comic mortar lines
                val bevelX = if (dx >= 0) x0 else x0 + wallW - max(2, ink)
                buf.fillRect(bevelX, y0, max(2, ink), h, propLight)
                val step = max(18, (14f * scale).roundToInt())
                for (ry in y0 + step until groundY step step) {
                    buf.fillRect(x0 + 2, ry, wallW - 4, max(1, (0.6f * scale).roundToInt()), propMid)
                }
                buf.strokeRectThick(x0, y0, wallW, h, max(1, ink - 1), outline)
            }

            StageProp.FLOOR_MAT -> {
                val matW = minOf(buf.width - 36, (94f * scale).roundToInt())
                val matH = max(5, (2.6f * scale).roundToInt())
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
     * Renders a muted 2x2 halftone comic afterimage silhouette of the move's start pose.
     */
    fun drawGhostSkeleton(
        buf: PixelBuffer,
        skel: EvaluatedSkeleton,
        palette: Palette
    ) {
        val s = skel.scale
        val ghost = palette.colorAt(Palettes.GHOST_FILL)
        drawLimb(buf, skel, JointId.L_SHOULDER, JointId.L_ELBOW, 2.8f * s, 2.2f * s, ghost, halftone = true)
        drawLimb(buf, skel, JointId.L_ELBOW, JointId.L_WRIST, 2.1f * s, 1.7f * s, ghost, halftone = true)
        drawLimb(buf, skel, JointId.R_SHOULDER, JointId.R_ELBOW, 2.8f * s, 2.2f * s, ghost, halftone = true)
        drawLimb(buf, skel, JointId.R_ELBOW, JointId.R_WRIST, 2.1f * s, 1.7f * s, ghost, halftone = true)
        drawLimb(buf, skel, JointId.L_HIP, JointId.L_KNEE, 3.6f * s, 2.7f * s, ghost, halftone = true)
        drawLimb(buf, skel, JointId.L_KNEE, JointId.L_ANKLE, 2.7f * s, 2.0f * s, ghost, halftone = true)
        drawLimb(buf, skel, JointId.R_HIP, JointId.R_KNEE, 3.6f * s, 2.7f * s, ghost, halftone = true)
        drawLimb(buf, skel, JointId.R_KNEE, JointId.R_ANKLE, 2.7f * s, 2.0f * s, ghost, halftone = true)
        drawLimb(buf, skel, JointId.PELVIS, JointId.LUMBAR, 4.6f * s, 4.1f * s, ghost, halftone = true)
        drawLimb(buf, skel, JointId.LUMBAR, JointId.CHEST, 4.3f * s, 5.8f * s, ghost, halftone = true)
        drawLimb(buf, skel, JointId.CHEST, JointId.NECK, 2.3f * s, 2.1f * s, ghost, halftone = true)
        val head = skel.joint(JointId.HEAD)
        buf.drawCircleFilled(head.x.roundToInt(), head.y.roundToInt(), skel.headRadius, ghost, halftone = true)
    }

    /**
     * Renders the main comic character with per-part ink outlines, tapered limbs,
     * 2-tone cel highlights, directional face silhouette, and optional comic tension cues.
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
        val s = skel.scale
        val inkPad = max(1.5f, 0.42f * s)

        val outline = palette.colorAt(Palettes.OUTLINE)
        val topNear = palette.colorAt(Palettes.TOP_NEAR)
        val topFar = palette.colorAt(Palettes.TOP_FAR)
        val topHi = palette.colorAt(Palettes.TOP_HI)
        val pantsNear = palette.colorAt(Palettes.PANTS_NEAR)
        val pantsFar = palette.colorAt(Palettes.PANTS_FAR)
        val pantsHi = palette.colorAt(Palettes.PANTS_HI)
        val skinNear = palette.colorAt(Palettes.SKIN_NEAR)
        val skinFar = palette.colorAt(Palettes.SKIN_FAR)
        val skinHi = palette.colorAt(Palettes.SKIN_HI)
        val shoe = palette.colorAt(Palettes.SHOE)

        // Halftone ghost silhouette behind main figure (comic start -> peak echo)
        if (ghostSkeleton != null && showFocusCues) {
            drawGhostSkeleton(buf, ghostSkeleton, palette)
        }

        // Ground contact shadow ellipse
        val shadowCx = ((skel.minX + skel.maxX) * 0.5f).roundToInt()
        val shadowRx = max(12f, (skel.maxX - skel.minX) * 0.42f)
        val shadowRy = max(2.5f, 1.3f * s)
        buf.fillEllipse(shadowCx, (skel.maxY - 1f).roundToInt(), shadowRx, shadowRy, outline, halftone = true)

        val leftIsFar = skel.facing == Facing.SIDE_RIGHT

        fun drawArmPart(shoulderId: JointId, elbowId: JointId, wristId: JointId, isFar: Boolean) {
            val sleeve = if (isFar) topFar else topNear
            val skin = if (isFar) skinFar else skinNear
            val sh = skel.joint(shoulderId)
            val el = skel.joint(elbowId)
            val wr = skel.joint(wristId)

            val rSh = 2.85f * s
            val rEl = 2.25f * s
            val rWr = 1.65f * s
            val handR = 2.15f * s

            // Midpoint for crisp short-sleeve cuff
            val cuffX = sh.x + (el.x - sh.x) * 0.72f
            val cuffY = sh.y + (el.y - sh.y) * 0.72f
            val rCuff = rSh + (rEl - rSh) * 0.72f

            // Ink outline per arm segment so arm separates cleanly over torso
            buf.drawTaperedLimb(sh.x, sh.y, rSh + inkPad, el.x, el.y, rEl + inkPad, outline)
            buf.drawTaperedLimb(el.x, el.y, rEl + inkPad, wr.x, wr.y, rWr + inkPad, outline)
            buf.drawCircleFilled(wr.x.roundToInt(), wr.y.roundToInt(), handR + inkPad, outline)

            // Skin forearm & hand first, then crisp shirt sleeve cap over top
            buf.drawTaperedLimb(cuffX, cuffY, rCuff * 0.94f, el.x, el.y, rEl, skin)
            buf.drawTaperedLimb(el.x, el.y, rEl, wr.x, wr.y, rWr, skin)
            buf.drawCircleFilled(wr.x.roundToInt(), wr.y.roundToInt(), handR, skin)
            buf.drawTaperedLimb(sh.x, sh.y, rSh, cuffX, cuffY, rCuff, sleeve)

            // Crisp cel highlight on near arm
            if (!isFar) {
                drawHighlightEdge(buf, sh, Vec2(cuffX, cuffY), rSh * 0.42f, rCuff * 0.36f, max(1f, 0.34f * s), topHi)
                drawHighlightEdge(buf, el, wr, rEl * 0.38f, rWr * 0.28f, max(1f, 0.28f * s), skinHi)
            }
        }

        fun drawLegOutline(hipId: JointId, kneeId: JointId, ankleId: JointId, footTip: Vec2) {
            val hip = skel.joint(hipId)
            val knee = skel.joint(kneeId)
            val ankle = skel.joint(ankleId)
            buf.drawTaperedLimb(hip.x, hip.y, 3.7f * s + inkPad, knee.x, knee.y, 2.85f * s + inkPad, outline)
            buf.drawTaperedLimb(knee.x, knee.y, 2.85f * s + inkPad, ankle.x, ankle.y, 2.05f * s + inkPad, outline)
            buf.drawTaperedLimb(ankle.x, ankle.y, 2.25f * s + inkPad, footTip.x, footTip.y, 1.85f * s + inkPad, outline)
        }

        fun drawLegFill(hipId: JointId, kneeId: JointId, ankleId: JointId, footTip: Vec2, isFar: Boolean) {
            val pants = if (isFar) pantsFar else pantsNear
            val hip = skel.joint(hipId)
            val knee = skel.joint(kneeId)
            val ankle = skel.joint(ankleId)
            val rHip = 3.7f * s
            val rKnee = 2.85f * s
            val rAnk = 2.05f * s

            buf.drawTaperedLimb(hip.x, hip.y, rHip, knee.x, knee.y, rKnee, pants)
            buf.drawTaperedLimb(knee.x, knee.y, rKnee, ankle.x, ankle.y, rAnk, pants)

            if (!isFar) {
                drawHighlightEdge(buf, hip, knee, rHip * 0.44f, rKnee * 0.36f, max(1f, 0.36f * s), pantsHi)
                drawHighlightEdge(buf, knee, ankle, rKnee * 0.40f, rAnk * 0.30f, max(1f, 0.30f * s), pantsHi)
            }

            // Crisp sneaker + flush sole line
            buf.drawTaperedLimb(ankle.x, ankle.y, 2.25f * s, footTip.x, footTip.y, 1.85f * s, shoe)
            val soleY = (max(ankle.y, footTip.y) + 0.65f * s).roundToInt()
            val sx0 = minOf(ankle.x, footTip.x).roundToInt()
            val sx1 = maxOf(ankle.x, footTip.x).roundToInt()
            if (sx1 > sx0) {
                buf.fillRect(sx0, soleY, sx1 - sx0, max(2, (0.65f * s).roundToInt()), palette.colorAt(Palettes.TEXT_DIM))
            }
        }

        // 1. Far arm
        if (leftIsFar) {
            drawArmPart(JointId.L_SHOULDER, JointId.L_ELBOW, JointId.L_WRIST, true)
        } else {
            drawArmPart(JointId.R_SHOULDER, JointId.R_ELBOW, JointId.R_WRIST, skel.facing == Facing.SIDE_LEFT)
        }

        // 2. Both leg outlines + pelvis/torso outline first (prevents doll-joint hip crease!)
        val pel = skel.joint(JointId.PELVIS)
        val lum = skel.joint(JointId.LUMBAR)
        val ch = skel.joint(JointId.CHEST)
        val nk = skel.joint(JointId.NECK)

        val torsoBotR = 4.6f * s
        val waistR = 4.2f * s
        val chestR = if (skel.facing == Facing.SIDE_RIGHT || skel.facing == Facing.SIDE_LEFT) 4.6f * s else 5.9f * s

        drawLegOutline(JointId.L_HIP, JointId.L_KNEE, JointId.L_ANKLE, skel.lFootTip)
        drawLegOutline(JointId.R_HIP, JointId.R_KNEE, JointId.R_ANKLE, skel.rFootTip)
        buf.drawTaperedLimb(pel.x, pel.y, torsoBotR + inkPad, lum.x, lum.y, waistR + inkPad, outline)
        buf.drawTaperedLimb(lum.x, lum.y, waistR + inkPad, ch.x, ch.y, chestR + inkPad, outline)
        buf.drawTaperedLimb(ch.x, ch.y, 2.25f * s + inkPad, nk.x, nk.y, 2.0f * s + inkPad, outline)

        // 3. Far leg fill
        if (leftIsFar) {
            drawLegFill(JointId.L_HIP, JointId.L_KNEE, JointId.L_ANKLE, skel.lFootTip, true)
        } else {
            drawLegFill(JointId.R_HIP, JointId.R_KNEE, JointId.R_ANKLE, skel.rFootTip, skel.facing == Facing.SIDE_LEFT)
        }

        // 4. Neck drawn BEFORE shirt top so collar cleanly cuts the neck base!
        buf.drawTaperedLimb(ch.x, ch.y, 2.15f * s, nk.x, nk.y, 1.95f * s, skinNear)

        // 6. Shirt torso fill + cel highlight, THEN trousers pelvis over bottom hemisphere (zero orange poke!)
        buf.drawTaperedLimb(lum.x, lum.y, waistR, ch.x, ch.y, chestR, topNear)
        drawHighlightEdge(buf, lum, ch, waistR * 0.44f, chestR * 0.52f, max(1.2f, 0.48f * s), topHi)

        // Re-cover trouser pelvis above any shirt capsule bottom curve at every torso angle
        buf.drawTaperedLimb(pel.x, pel.y, torsoBotR, lum.x, lum.y, waistR, pantsNear)
        if (leftIsFar) {
            drawLegFill(JointId.R_HIP, JointId.R_KNEE, JointId.R_ANKLE, skel.rFootTip, false)
        } else {
            drawLegFill(JointId.L_HIP, JointId.L_KNEE, JointId.L_ANKLE, skel.lFootTip, false)
        }

        // Crisp waist belt + buckle right on the lumbar seam
        val bandY = lum.y.roundToInt()
        val bandW = (waistR * 2.1f).roundToInt()
        val beltH = max(4, (1.6f * s).roundToInt())
        buf.fillRect(lum.x.roundToInt() - bandW / 2, bandY - beltH / 2, bandW, beltH, shoe)
        buf.fillRect(lum.x.roundToInt() - bandW / 2, bandY - beltH / 2 - 1, bandW, 1, outline)
        buf.fillRect(lum.x.roundToInt() - bandW / 2, bandY + beltH / 2, bandW, 1, outline)
        val buckleW = max(6, (2.2f * s).roundToInt())
        buf.fillRect(lum.x.roundToInt() - buckleW / 2, bandY - beltH / 2, buckleW, beltH, palette.colorAt(Palettes.PROP_LIGHT))

        // 7. Comic Stylized Head (dome hair cap covering entire crown, sculpted jaw, crisp eyes/nose)
        val head = skel.joint(JointId.HEAD)
        val hx = head.x.roundToInt()
        val hy = head.y.roundToInt()
        val hr = skel.headRadius

        val jawDx = when (skel.facing) {
            Facing.SIDE_RIGHT -> (1.2f * s).roundToInt()
            Facing.SIDE_LEFT -> -(1.2f * s).roundToInt()
            else -> 0
        }
        val jawY = (hy + hr * 0.42f).roundToInt()
        val jawR = hr * 0.70f

        // Outline
        buf.drawCircleFilled(hx, hy, hr + inkPad, outline)
        buf.drawCircleFilled(hx + jawDx, jawY, jawR + inkPad, outline)

        // Head fill
        buf.drawCircleFilled(hx, hy, hr, skinNear)
        buf.drawCircleFilled(hx + jawDx, jawY, jawR, skinNear)
        // Rim highlight on cheek/forehead
        buf.drawCircleFilled(hx - (1.4f * s).roundToInt(), hy - (0.3f * s).roundToInt(), hr * 0.30f, skinHi)

        // Dome hair cap covering the ENTIRE upper crown (zero bald sliver, zero flat brick!)
        val hairCutY = (hy - hr * 0.28f).roundToInt()
        val hairOutlineR = (hr + inkPad * 0.75f).toInt()
        for (py in (hy - hairOutlineR)..hairCutY) {
            val dy = py - hy
            for (px in (hx - hairOutlineR)..(hx + hairOutlineR)) {
                val dx = px - hx
                val distSq = dx * dx + dy * dy
                if (distSq <= hr * hr) {
                    buf.setPixel(px, py, shoe)
                } else if (distSq <= (hr + inkPad * 0.65f) * (hr + inkPad * 0.65f)) {
                    buf.setPixel(px, py, outline)
                }
            }
        }
        // Subtle curved hair shine highlight
        buf.fillEllipse(
            hx - (hr * 0.25f).roundToInt(),
            hy - (hr * 0.62f).roundToInt(),
            hr * 0.36f,
            max(1.5f, hr * 0.14f),
            palette.colorAt(Palettes.PROP_LIGHT)
        )

        // Directional face + side hair sweep
        when (skel.facing) {
            Facing.SIDE_RIGHT -> {
                buf.fillRect(hx - (hr * 0.98f).roundToInt(), hairCutY - 1, (hr * 0.62f).roundToInt(), (hr * 0.85f).roundToInt(), shoe)
                buf.fillTriangle(
                    hx + (hr * 0.92f).roundToInt(), hy - (0.4f * s).roundToInt(),
                    hx + (hr * 1.32f).roundToInt(), hy + (0.9f * s).roundToInt(),
                    hx + (hr * 0.86f).roundToInt(), hy + (1.5f * s).roundToInt(),
                    skinNear
                )
                buf.drawCircleFilled(hx - (1.4f * s).roundToInt(), hy + (0.6f * s).roundToInt(), max(2f, 1.0f * s), skinFar)
                val ex = hx + (hr * 0.50f).roundToInt()
                val ey = hy + (0.1f * s).roundToInt()
                val eyeSz = max(2, (0.85f * s).roundToInt())
                buf.fillRect(ex, ey, eyeSz, eyeSz, outline)
                buf.fillRect(ex - 1, ey - max(2, (0.8f * s).roundToInt()), eyeSz + 2, max(1, (0.45f * s).roundToInt()), shoe)
            }
            Facing.SIDE_LEFT -> {
                buf.fillRect(hx + (hr * 0.36f).roundToInt(), hairCutY - 1, (hr * 0.62f).roundToInt(), (hr * 0.85f).roundToInt(), shoe)
                buf.fillTriangle(
                    hx - (hr * 0.92f).roundToInt(), hy - (0.4f * s).roundToInt(),
                    hx - (hr * 1.32f).roundToInt(), hy + (0.9f * s).roundToInt(),
                    hx - (hr * 0.86f).roundToInt(), hy + (1.5f * s).roundToInt(),
                    skinNear
                )
                buf.drawCircleFilled(hx + (1.4f * s).roundToInt(), hy + (0.6f * s).roundToInt(), max(2f, 1.0f * s), skinFar)
                val ex = hx - (hr * 0.50f).roundToInt() - max(2, (0.85f * s).roundToInt())
                val ey = hy + (0.1f * s).roundToInt()
                val eyeSz = max(2, (0.85f * s).roundToInt())
                buf.fillRect(ex, ey, eyeSz, eyeSz, outline)
                buf.fillRect(ex - 1, ey - max(2, (0.8f * s).roundToInt()), eyeSz + 2, max(1, (0.45f * s).roundToInt()), shoe)
            }
            Facing.FRONT -> {
                val eyeSz = max(2, (0.85f * s).roundToInt())
                val eyeOff = (hr * 0.38f).roundToInt()
                val ey = hy + (0.2f * s).roundToInt()
                buf.fillRect(hx - eyeOff - eyeSz / 2, ey, eyeSz, eyeSz, outline)
                buf.fillRect(hx + eyeOff - eyeSz / 2, ey, eyeSz, eyeSz, outline)
                val browY = ey - max(2, (0.8f * s).roundToInt())
                buf.fillRect(hx - eyeOff - eyeSz, browY, eyeSz + 2, max(1, (0.45f * s).roundToInt()), shoe)
                buf.fillRect(hx + eyeOff - 1, browY, eyeSz + 2, max(1, (0.45f * s).roundToInt()), shoe)
            }
            Facing.THREE_QUARTER -> {
                val eyeSz = max(2, (0.85f * s).roundToInt())
                val ey = hy + (0.2f * s).roundToInt()
                buf.fillRect(hx - (hr * 0.1f).roundToInt(), ey, eyeSz, eyeSz, outline)
                buf.fillRect(hx + (hr * 0.50f).roundToInt(), ey, eyeSz, eyeSz, outline)
            }
        }

        // 8. Near arm (drawn ON TOP of torso with its own crisp outline!)
        if (leftIsFar) {
            drawArmPart(JointId.R_SHOULDER, JointId.R_ELBOW, JointId.R_WRIST, false)
        } else {
            drawArmPart(JointId.L_SHOULDER, JointId.L_ELBOW, JointId.L_WRIST, false)
        }

        // 5. Comic tension ticks & bold outlined motion arrows (only in ALERT / ACTIVE)
        if (showFocusCues) {
            val focus = skel.joint(focusJoint)
            val accent = palette.colorAt(highlightColorSlot)
            val stepPulse = ((animTimeSec * 2.5f).toInt() and 1) == 0
            drawComicTensionTicks(buf, focus.x, focus.y, s, accent, outline, stepPulse)

            if (skel.cueArrow != CueArrow.NONE) {
                drawComicArrow(
                    buf = buf,
                    arrow = skel.cueArrow,
                    fx = focus.x.roundToInt(),
                    fy = focus.y.roundToInt(),
                    scale = s,
                    color = accent,
                    outline = outline,
                    stepOffset = if (stepPulse) 0 else max(3, (1.5f * s).roundToInt())
                )
            }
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

    private fun drawLimb(
        buf: PixelBuffer,
        skel: EvaluatedSkeleton,
        aId: JointId,
        bId: JointId,
        r0: Float,
        r1: Float,
        argb: Int,
        halftone: Boolean = false
    ) {
        val a = skel.joint(aId)
        val b = skel.joint(bId)
        buf.drawTaperedLimb(a.x, a.y, r0, b.x, b.y, r1, argb, halftone)
    }

    /**
     * Draws a crisp cel-shading rim stripe along the top-left normal of segment `(a -> b)`.
     */
    private fun drawHighlightEdge(
        buf: PixelBuffer,
        a: Vec2,
        b: Vec2,
        offsetA: Float,
        offsetB: Float,
        radius: Float,
        color: Int
    ) {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = hypot(dx, dy)
        if (len < 1e-3f) return
        // Perpendicular choosing whichever points closer to top-left (-0.707, -0.707)
        var nx = -dy / len
        var ny = dx / len
        if (nx + ny > 0f) {
            nx = -nx
            ny = -ny
        }
        buf.drawTaperedLimb(
            a.x + nx * offsetA, a.y + ny * offsetA, radius,
            b.x + nx * offsetB, b.y + ny * offsetB, radius * 0.85f,
            color
        )
    }

    /**
     * Three bold radiating comic tension ticks around [focusJoint].
     */
    private fun drawComicTensionTicks(
        buf: PixelBuffer,
        fx: Float,
        fy: Float,
        scale: Float,
        accent: Int,
        outline: Int,
        pulseOut: Boolean
    ) {
        val innerR = (if (pulseOut) 7.4f else 6.0f) * scale
        val outerR = (if (pulseOut) 11.2f else 9.0f) * scale
        val tickW = max(2.2f, 0.85f * scale)
        val angles = doubleArrayOf(-PI * 0.82, -PI * 0.50, -PI * 0.18)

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
        val len = max(20, (7.5f * scale).roundToInt())
        val shaftW = max(4, (1.5f * scale).roundToInt())
        val headW = max(10, (3.6f * scale).roundToInt())
        val headL = max(10, (3.2f * scale).roundToInt())
        val dist = max(28, (11.5f * scale).roundToInt())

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
                val r = max(14f, 4.4f * scale)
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
                val spread = max(24, (9f * scale).roundToInt()) + stepOffset
                val ay = fy.coerceIn(76, buf.height - 170)
                drawBlockArrow(buf, fx - spread + len / 2, ay, fx - spread - len / 2, ay, shaftW, headW, headL, color, outline)
                drawBlockArrow(buf, fx + spread - len / 2, ay, fx + spread + len / 2, ay, shaftW, headW, headL, color, outline)
            }
            CueArrow.CONTRACT -> {
                val spread = max(32, (12f * scale).roundToInt()) - stepOffset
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

        // Ink pass
        buf.drawThickLine(x0, y0, sx1, sy1, shaftW + 4, outline)
        drawArrowHead(buf, x1, y1, ux, uy, headW + 4, headL + 4, outline, outline)
        // Fill pass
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
        if (color != outline) {
            buf.fillTriangle(tipX, tipY, lx, ly, rx, ry, color)
        } else {
            buf.fillTriangle(tipX, tipY, lx, ly, rx, ry, outline)
        }
    }
}
