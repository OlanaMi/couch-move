package com.movecoach.render

import com.movecoach.rig.Facing
import com.movecoach.rig.Vec2
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * High-resolution native art-pixel head renderer for the RPG fitness character.
 *
 * Renders directly onto [SpriteCanvas] at full art-pixel resolution (no blocky 22x22
 * upscale!), preserving the exact silver-slate tousled hair, warm peach cel-shaded
 * skin, and expressive blue-teal eyes across all facings and tilt angles.
 */
object PixelHeadRenderer {

    fun drawHead(
        canvas: SpriteCanvas,
        cx: Float,
        cy: Float,
        headRadiusArt: Float,
        facing: Facing,
        headTiltDeg: Float,
        partId: Byte = SpriteCanvas.PART_HEAD
    ) {
        val r = headRadiusArt.coerceAtLeast(10f)
        val flipX = facing == Facing.SIDE_LEFT
        val effectiveFacing = if (flipX) Facing.SIDE_RIGHT else facing
        val tiltRad = (-headTiltDeg) * (PI / 180.0)
        val cosT = cos(tiltRad).toFloat()
        val sinT = sin(tiltRad).toFloat()

        fun pt(u: Float, v: Float): Vec2 {
            val lu = (if (flipX) -u else u) * r
            val lv = v * r
            return Vec2(
                cx + lu * cosT - lv * sinT,
                cy + lu * sinT + lv * cosT
            )
        }

        fun circle(u: Float, v: Float, radU: Float, slot: Int) {
            val p = pt(u, v)
            canvas.fillCircle(p.x, p.y, radU * r, slot, partId)
        }

        fun ellipse(u: Float, v: Float, rxU: Float, ryU: Float, slot: Int) {
            val p = pt(u, v)
            fillRotatedEllipse(canvas, p.x, p.y, rxU * r, ryU * r, tiltRad.toFloat(), slot, partId)
        }

        fun tri(u0: Float, v0: Float, u1: Float, v1: Float, u2: Float, v2: Float, slot: Int) {
            val p0 = pt(u0, v0)
            val p1 = pt(u1, v1)
            val p2 = pt(u2, v2)
            canvas.fillTriangle(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, slot, partId)
        }

        fun quad(u0: Float, v0: Float, u1: Float, v1: Float, u2: Float, v2: Float, u3: Float, v3: Float, slot: Int) {
            val p0 = pt(u0, v0)
            val p1 = pt(u1, v1)
            val p2 = pt(u2, v2)
            val p3 = pt(u3, v3)
            canvas.fillQuad(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, p3.x, p3.y, slot, partId)
        }

        fun lineCrease(u0: Float, v0: Float, u1: Float, v1: Float, thickU: Float, slot: Int) {
            val p0 = pt(u0, v0)
            val p1 = pt(u1, v1)
            canvas.drawLimbQuad(p0.x, p0.y, p1.x, p1.y, thickU * r, thickU * r * 0.7f, slot, 0, 0, partId, capStart = false, capEnd = false)
        }

        // 1. Ears + sculpted RPG face base
        when (effectiveFacing) {
            Facing.FRONT -> {
                circle(-0.82f, 0.14f, 0.22f, Palettes.SKIN_FAR)
                circle(0.82f, 0.14f, 0.22f, Palettes.SKIN_FAR)
                circle(-0.80f, 0.14f, 0.14f, Palettes.SKIN_NEAR)
                circle(0.80f, 0.14f, 0.14f, Palettes.SKIN_NEAR)
                // Cranium + softly tapered anime/RPG jaw (smooth cel shading, no diagonal slit)
                ellipse(0f, -0.02f, 0.80f, 0.84f, Palettes.SKIN_NEAR)
                tri(-0.74f, 0.16f, 0.74f, 0.16f, 0f, 1.00f, Palettes.SKIN_NEAR)
                circle(0f, 0.78f, 0.24f, Palettes.SKIN_NEAR)
                // Soft curved shadow under right jaw & chin (clean 2-tone cel)
                ellipse(0.32f, 0.56f, 0.34f, 0.24f, Palettes.SKIN_FAR)
                ellipse(0f, 0.82f, 0.22f, 0.12f, Palettes.SKIN_FAR)
                // Re-fill smooth central face cheek so shadow stays tucked on the jaw edge
                ellipse(-0.04f, 0.42f, 0.54f, 0.44f, Palettes.SKIN_NEAR)
                // Forehead/cheekbone warm highlight
                ellipse(-0.28f, 0.36f, 0.24f, 0.16f, Palettes.SKIN_HI)
                // Under-bang soft shadow
                ellipse(0f, -0.22f, 0.72f, 0.16f, Palettes.SKIN_FAR)
            }

            Facing.THREE_QUARTER -> {
                circle(-0.82f, 0.14f, 0.22f, Palettes.SKIN_FAR)
                circle(-0.78f, 0.14f, 0.14f, Palettes.SKIN_NEAR)
                ellipse(0.02f, -0.02f, 0.78f, 0.84f, Palettes.SKIN_NEAR)
                tri(-0.72f, 0.18f, 0.74f, 0.20f, 0.10f, 1.00f, Palettes.SKIN_NEAR)
                circle(0.10f, 0.78f, 0.24f, Palettes.SKIN_NEAR)
                // Soft curved cheek & jaw shade
                ellipse(-0.30f, 0.56f, 0.34f, 0.24f, Palettes.SKIN_FAR)
                ellipse(0.06f, 0.42f, 0.54f, 0.44f, Palettes.SKIN_NEAR)
                ellipse(0.28f, 0.34f, 0.22f, 0.16f, Palettes.SKIN_HI)
                ellipse(0.02f, -0.22f, 0.70f, 0.16f, Palettes.SKIN_FAR)
            }

            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> {
                // Back cranium + sculpted side jaw
                ellipse(-0.08f, -0.04f, 0.78f, 0.82f, Palettes.SKIN_NEAR)
                quad(-0.62f, 0.22f, 0.64f, 0.08f, 0.56f, 0.78f, -0.20f, 0.88f, Palettes.SKIN_NEAR)
                circle(0.24f, 0.74f, 0.26f, Palettes.SKIN_NEAR)
                // Soft tucked anime/RPG profile nose
                tri(0.58f, 0.10f, 0.86f, 0.29f, 0.60f, 0.41f, Palettes.SKIN_NEAR)
                tri(0.62f, 0.31f, 0.84f, 0.29f, 0.60f, 0.43f, Palettes.SKIN_FAR)
                // Jaw underside cel shadow
                quad(-0.38f, 0.66f, 0.38f, 0.68f, 0.16f, 0.92f, -0.28f, 0.86f, Palettes.SKIN_FAR)
                // Cheek rim highlight
                ellipse(0.24f, 0.36f, 0.20f, 0.14f, Palettes.SKIN_HI)
                // Under-bang soft shadow
                ellipse(0.18f, -0.20f, 0.46f, 0.14f, Palettes.SKIN_FAR)
                // Ear with warm inner recess
                circle(-0.24f, 0.20f, 0.22f, Palettes.SKIN_NEAR)
                circle(-0.24f, 0.20f, 0.12f, Palettes.SKIN_FAR)
            }
        }

        // 2. High-detail expressive RPG eyes & brows
        fun drawEye(eu: Float, ev: Float, ew: Float, eh: Float, lookShift: Float = 0f) {
            // White sclera background
            ellipse(eu, ev, ew * 1.05f, eh * 1.02f, Palettes.EYE_GLINT)
            // Upper dark lash arch
            quad(
                eu - ew * 1.08f, ev - eh * 0.95f,
                eu + ew * 1.08f, ev - eh * 0.95f,
                eu + ew * 1.00f, ev - eh * 0.56f,
                eu - ew * 1.00f, ev - eh * 0.56f,
                Palettes.EYE_PUPIL
            )
            // Blue-teal iris
            ellipse(eu + lookShift, ev + eh * 0.08f, ew * 0.72f, eh * 0.88f, Palettes.EYE_IRIS)
            // Dark pupil core
            ellipse(eu + lookShift, ev + eh * 0.05f, ew * 0.36f, eh * 0.50f, Palettes.EYE_PUPIL)
            // Crisp upper-left catchlight
            circle(eu + lookShift - ew * 0.28f, ev - eh * 0.28f, ew * 0.26f, Palettes.EYE_GLINT)
            // Subtle lower-right glint speck
            circle(eu + lookShift + ew * 0.28f, ev + eh * 0.36f, ew * 0.13f, Palettes.EYE_GLINT)
            // Soft bottom lash tick
            lineCrease(eu - ew * 0.75f, ev + eh * 0.94f, eu + ew * 0.75f, ev + eh * 0.94f, 0.032f, Palettes.SKIN_OUTLINE)
            // Eyebrow slightly above
            lineCrease(eu - ew * 1.1f, ev - eh * 1.38f, eu + ew * 1.05f, ev - eh * 1.44f, 0.045f, Palettes.HAIR_DARK)
        }

        when (effectiveFacing) {
            Facing.FRONT -> {
                drawEye(-0.34f, 0.18f, 0.19f, 0.27f, 0f)
                drawEye(0.34f, 0.18f, 0.19f, 0.27f, 0f)
                // Tiny calm nose dot & subtle warm mouth dash
                circle(0f, 0.48f, 0.055f, Palettes.SKIN_FAR)
                lineCrease(-0.14f, 0.70f, 0.14f, 0.70f, 0.030f, Palettes.SKIN_FAR)
            }
            Facing.THREE_QUARTER -> {
                drawEye(-0.20f, 0.18f, 0.16f, 0.26f, 0.03f)
                drawEye(0.36f, 0.18f, 0.19f, 0.27f, 0.03f)
                circle(0.16f, 0.48f, 0.055f, Palettes.SKIN_FAR)
                lineCrease(0.02f, 0.70f, 0.26f, 0.69f, 0.030f, Palettes.SKIN_FAR)
            }
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> {
                drawEye(0.40f, 0.16f, 0.16f, 0.26f, 0.04f)
                lineCrease(0.48f, 0.62f, 0.64f, 0.61f, 0.030f, Palettes.SKIN_FAR)
            }
        }

        // 3. Multi-lock tousled silver-slate hair (volume crown + cel sheen + layered bangs)
        when (effectiveFacing) {
            Facing.FRONT, Facing.THREE_QUARTER -> {
                // Full back-crown dome (shadow + mid)
                ellipse(0f, -0.44f, 0.96f, 0.62f, Palettes.HAIR_DARK)
                ellipse(-0.02f, -0.50f, 0.92f, 0.56f, Palettes.HAIR_MID)
                // Side volume framing temples
                tri(-0.96f, -0.48f, -0.68f, -0.10f, -0.88f, 0.34f, Palettes.HAIR_DARK)
                tri(-0.88f, -0.48f, -0.58f, -0.06f, -0.78f, 0.28f, Palettes.HAIR_MID)
                tri(0.96f, -0.48f, 0.68f, -0.10f, 0.88f, 0.34f, Palettes.HAIR_DARK)
                tri(0.88f, -0.48f, 0.58f, -0.06f, 0.78f, 0.28f, Palettes.HAIR_MID)

                // Bright silver-white crescent sheen on top-left crown
                ellipse(-0.34f, -0.68f, 0.42f, 0.22f, Palettes.HAIR_HI)
                ellipse(0.18f, -0.76f, 0.28f, 0.12f, Palettes.HAIR_HI)

                // 6 layered tousled bangs sweeping cleanly above eyes
                tri(-0.82f, -0.42f, -0.46f, -0.42f, -0.72f, 0.18f, Palettes.HAIR_DARK)
                tri(-0.76f, -0.46f, -0.38f, -0.46f, -0.66f, 0.14f, Palettes.HAIR_MID)

                tri(-0.50f, -0.48f, -0.12f, -0.48f, -0.28f, 0.04f, Palettes.HAIR_MID)
                tri(-0.46f, -0.52f, -0.20f, -0.52f, -0.30f, -0.14f, Palettes.HAIR_HI)

                tri(-0.18f, -0.50f, 0.20f, -0.50f, -0.04f, 0.12f, Palettes.HAIR_MID)
                tri(-0.12f, -0.52f, 0.12f, -0.52f, -0.02f, -0.10f, Palettes.HAIR_HI)

                tri(0.14f, -0.48f, 0.52f, -0.48f, 0.32f, 0.02f, Palettes.HAIR_MID)
                tri(0.42f, -0.44f, 0.80f, -0.40f, 0.66f, 0.18f, Palettes.HAIR_DARK)
                tri(0.42f, -0.46f, 0.72f, -0.44f, 0.56f, 0.08f, Palettes.HAIR_MID)

                // Subtle cool slate lock creases (soft, layered strands instead of harsh black ticks)
                lineCrease(-0.48f, -0.44f, -0.60f, -0.02f, 0.022f, Palettes.HAIR_DARK)
                lineCrease(-0.16f, -0.46f, -0.26f, -0.06f, 0.022f, Palettes.HAIR_DARK)
                lineCrease(0.16f, -0.44f, 0.06f, 0.00f, 0.022f, Palettes.HAIR_DARK)
                lineCrease(0.46f, -0.40f, 0.40f, -0.06f, 0.022f, Palettes.HAIR_DARK)

                // Top hair cowlick tufts for lively silhouette
                tri(-0.16f, -0.96f, 0.08f, -0.96f, -0.28f, -1.14f, Palettes.HAIR_MID)
                tri(0.12f, -0.92f, 0.34f, -0.88f, 0.24f, -1.10f, Palettes.HAIR_HI)
            }

            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> {
                // Full back-of-head layered tufts
                ellipse(-0.16f, -0.40f, 0.94f, 0.66f, Palettes.HAIR_DARK)
                ellipse(-0.14f, -0.48f, 0.88f, 0.58f, Palettes.HAIR_MID)
                // Back neck sweep
                tri(-1.04f, -0.18f, -0.36f, -0.18f, -0.96f, 0.56f, Palettes.HAIR_DARK)
                tri(-0.98f, -0.24f, -0.40f, -0.18f, -0.88f, 0.46f, Palettes.HAIR_MID)
                tri(-0.88f, 0.16f, -0.36f, 0.18f, -0.76f, 0.66f, Palettes.HAIR_DARK)

                // Crown bright silver crescent sheen
                ellipse(-0.22f, -0.70f, 0.46f, 0.20f, Palettes.HAIR_HI)
                ellipse(0.24f, -0.66f, 0.26f, 0.13f, Palettes.HAIR_HI)

                // Sideburn framing in front of ear
                tri(-0.14f, -0.22f, 0.12f, -0.22f, 0.02f, 0.46f, Palettes.HAIR_DARK)
                tri(-0.10f, -0.24f, 0.10f, -0.24f, 0.00f, 0.38f, Palettes.HAIR_MID)

                // Forward swept bangs overhanging forehead
                tri(0.06f, -0.58f, 0.66f, -0.46f, 0.72f, 0.04f, Palettes.HAIR_MID)
                tri(0.28f, -0.50f, 0.74f, -0.36f, 0.86f, 0.08f, Palettes.HAIR_DARK)
                tri(0.18f, -0.58f, 0.64f, -0.44f, 0.58f, -0.06f, Palettes.HAIR_HI)
                // Soft cool slate crease between front locks
                lineCrease(0.24f, -0.46f, 0.44f, -0.08f, 0.022f, Palettes.HAIR_DARK)
                lineCrease(-0.04f, -0.44f, 0.02f, 0.08f, 0.022f, Palettes.HAIR_DARK)
                // Crown tuft
                tri(-0.34f, -0.92f, -0.06f, -0.94f, -0.42f, -1.12f, Palettes.HAIR_MID)
                tri(0.02f, -0.94f, 0.28f, -0.88f, 0.24f, -1.10f, Palettes.HAIR_HI)
            }
        }
    }

    private fun fillRotatedEllipse(
        canvas: SpriteCanvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        angleRad: Float,
        slot: Int,
        partId: Byte
    ) {
        if (rx <= 0.1f || ry <= 0.1f || slot == 0) return
        val maxR = kotlin.math.ceil(max(rx, ry)).toInt() + 1
        val minX = max(0, cx.roundToInt() - maxR)
        val maxX = kotlin.math.min(canvas.width - 1, cx.roundToInt() + maxR)
        val minY = max(0, cy.roundToInt() - maxR)
        val maxY = kotlin.math.min(canvas.height - 1, cy.roundToInt() + maxR)
        val c = cos(-angleRad)
        val s = sin(-angleRad)
        val invRx2 = 1f / (rx * rx)
        val invRy2 = 1f / (ry * ry)

        for (py in minY..maxY) {
            val dy = py + 0.5f - cy
            val row = py * canvas.width
            for (px in minX..maxX) {
                val dx = px + 0.5f - cx
                val lx = dx * c - dy * s
                val ly = dx * s + dy * c
                if (lx * lx * invRx2 + ly * ly * invRy2 <= 1f) {
                    canvas.colorSlots[row + px] = slot
                    canvas.partIds[row + px] = partId
                }
            }
        }
    }
}
