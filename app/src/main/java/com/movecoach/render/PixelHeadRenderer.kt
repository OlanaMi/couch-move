package com.movecoach.render

import com.movecoach.rig.Facing
import com.movecoach.rig.Vec2
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * High-resolution angular RPG pixel-art head renderer.
 *
 * Uses crisp flat-edged polygons for the face, jawline, chin, and faceted hair crown
 * plus **clipped cel shading** (recoloring only pixels already painted with `SKIN_NEAR`),
 * so shadows and highlights never bulge past the silhouette!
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

        /**
         * Recolors only existing [matchSlot] pixels belonging to [partId] inside a quad.
         * Guarantees cel shadows and highlights never deform the face silhouette!
         */
        fun recolorQuad(
            u0: Float, v0: Float,
            u1: Float, v1: Float,
            u2: Float, v2: Float,
            u3: Float, v3: Float,
            matchSlot: Int,
            newSlot: Int
        ) {
            val p0 = pt(u0, v0)
            val p1 = pt(u1, v1)
            val p2 = pt(u2, v2)
            val p3 = pt(u3, v3)
            recolorTriangleClipped(canvas, p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, matchSlot, newSlot, partId)
            recolorTriangleClipped(canvas, p0.x, p0.y, p2.x, p2.y, p3.x, p3.y, matchSlot, newSlot, partId)
        }

        fun lineCrease(u0: Float, v0: Float, u1: Float, v1: Float, thickU: Float, slot: Int) {
            val p0 = pt(u0, v0)
            val p1 = pt(u1, v1)
            canvas.drawLimbQuad(p0.x, p0.y, p1.x, p1.y, thickU * r, thickU * r * 0.7f, slot, 0, 0, partId, capStart = false, capEnd = false)
        }

        // 1. Sleek ears + crisp angular RPG face polygon (zero bulging circles!)
        when (effectiveFacing) {
            Facing.FRONT -> {
                // Narrow ears tucked cleanly behind temples
                ellipse(-0.78f, 0.14f, 0.12f, 0.19f, Palettes.SKIN_FAR)
                ellipse(0.78f, 0.14f, 0.12f, 0.19f, Palettes.SKIN_FAR)
                ellipse(-0.76f, 0.14f, 0.07f, 0.13f, Palettes.SKIN_NEAR)
                ellipse(0.76f, 0.14f, 0.07f, 0.13f, Palettes.SKIN_NEAR)

                // Clean symmetric angular face: upper block -> tapered jaw -> crisp flat chin
                quad(-0.72f, -0.44f, 0.72f, -0.44f, 0.72f, 0.24f, -0.72f, 0.24f, Palettes.SKIN_NEAR)
                quad(-0.72f, 0.24f, 0.72f, 0.24f, 0.38f, 0.74f, -0.38f, 0.74f, Palettes.SKIN_NEAR)
                quad(-0.38f, 0.74f, 0.38f, 0.74f, 0.15f, 0.90f, -0.15f, 0.90f, Palettes.SKIN_NEAR)

                // Strictly clipped cel shading inside the face polygon
                recolorQuad(0.42f, 0.16f, 0.80f, 0.16f, 0.44f, 0.92f, 0.06f, 0.92f, Palettes.SKIN_NEAR, Palettes.SKIN_FAR)
                recolorQuad(-0.78f, -0.26f, 0.78f, -0.26f, 0.78f, -0.06f, -0.78f, -0.06f, Palettes.SKIN_NEAR, Palettes.SKIN_FAR)
                recolorQuad(-0.56f, 0.26f, -0.14f, 0.26f, -0.18f, 0.50f, -0.48f, 0.46f, Palettes.SKIN_NEAR, Palettes.SKIN_HI)
            }

            Facing.THREE_QUARTER -> {
                ellipse(-0.76f, 0.14f, 0.12f, 0.19f, Palettes.SKIN_FAR)
                ellipse(-0.74f, 0.14f, 0.07f, 0.13f, Palettes.SKIN_NEAR)

                quad(-0.70f, -0.44f, 0.70f, -0.44f, 0.68f, 0.26f, -0.68f, 0.24f, Palettes.SKIN_NEAR)
                quad(-0.68f, 0.24f, 0.68f, 0.26f, 0.40f, 0.74f, -0.32f, 0.74f, Palettes.SKIN_NEAR)
                quad(-0.32f, 0.74f, 0.40f, 0.74f, 0.20f, 0.90f, -0.08f, 0.90f, Palettes.SKIN_NEAR)

                recolorQuad(-0.76f, 0.18f, -0.36f, 0.18f, -0.04f, 0.92f, -0.40f, 0.92f, Palettes.SKIN_NEAR, Palettes.SKIN_FAR)
                recolorQuad(-0.76f, -0.26f, 0.76f, -0.26f, 0.76f, -0.06f, -0.76f, -0.06f, Palettes.SKIN_NEAR, Palettes.SKIN_FAR)
                recolorQuad(0.16f, 0.26f, 0.52f, 0.26f, 0.46f, 0.48f, 0.16f, 0.48f, Palettes.SKIN_NEAR, Palettes.SKIN_HI)
            }

            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> {
                // Crisp angular side profile cranium + jaw + chin (zero round ball chin!)
                quad(-0.68f, -0.44f, 0.60f, -0.44f, 0.62f, 0.14f, -0.64f, 0.24f, Palettes.SKIN_NEAR)
                quad(-0.56f, 0.22f, 0.62f, 0.12f, 0.56f, 0.72f, -0.22f, 0.78f, Palettes.SKIN_NEAR)
                quad(-0.22f, 0.76f, 0.56f, 0.70f, 0.42f, 0.86f, -0.06f, 0.86f, Palettes.SKIN_NEAR)

                // Crisp tucked profile nose
                tri(0.58f, 0.12f, 0.85f, 0.30f, 0.58f, 0.42f, Palettes.SKIN_NEAR)
                // Clipped underside jaw & under-bang shadow
                recolorQuad(-0.46f, 0.64f, 0.62f, 0.68f, 0.48f, 0.90f, -0.26f, 0.90f, Palettes.SKIN_NEAR, Palettes.SKIN_FAR)
                recolorQuad(-0.10f, -0.26f, 0.68f, -0.26f, 0.68f, -0.06f, -0.10f, -0.06f, Palettes.SKIN_NEAR, Palettes.SKIN_FAR)
                recolorQuad(0.14f, 0.26f, 0.46f, 0.26f, 0.42f, 0.46f, 0.14f, 0.46f, Palettes.SKIN_NEAR, Palettes.SKIN_HI)

                // Sleek ear with inner recess
                ellipse(-0.22f, 0.22f, 0.14f, 0.20f, Palettes.SKIN_NEAR)
                ellipse(-0.22f, 0.22f, 0.08f, 0.12f, Palettes.SKIN_FAR)
            }
        }

        // 2. Crisp expressive RPG eyes & brows
        fun drawEye(eu: Float, ev: Float, ew: Float, eh: Float, lookShift: Float = 0f) {
            ellipse(eu, ev, ew * 1.02f, eh * 1.00f, Palettes.EYE_GLINT)
            quad(
                eu - ew * 1.05f, ev - eh * 0.95f,
                eu + ew * 1.05f, ev - eh * 0.95f,
                eu + ew * 0.98f, ev - eh * 0.56f,
                eu - ew * 0.98f, ev - eh * 0.56f,
                Palettes.EYE_PUPIL
            )
            ellipse(eu + lookShift, ev + eh * 0.08f, ew * 0.70f, eh * 0.86f, Palettes.EYE_IRIS)
            ellipse(eu + lookShift, ev + eh * 0.05f, ew * 0.35f, eh * 0.48f, Palettes.EYE_PUPIL)
            circle(eu + lookShift - ew * 0.27f, ev - eh * 0.26f, ew * 0.25f, Palettes.EYE_GLINT)
            circle(eu + lookShift + ew * 0.26f, ev + eh * 0.35f, ew * 0.12f, Palettes.EYE_GLINT)
            lineCrease(eu - ew * 0.74f, ev + eh * 0.92f, eu + ew * 0.74f, ev + eh * 0.92f, 0.030f, Palettes.SKIN_OUTLINE)
            lineCrease(eu - ew * 1.08f, ev - eh * 1.36f, eu + ew * 1.02f, ev - eh * 1.42f, 0.042f, Palettes.HAIR_DARK)
        }

        when (effectiveFacing) {
            Facing.FRONT -> {
                drawEye(-0.33f, 0.16f, 0.18f, 0.26f, 0f)
                drawEye(0.33f, 0.16f, 0.18f, 0.26f, 0f)
                circle(0f, 0.46f, 0.048f, Palettes.SKIN_FAR)
                lineCrease(-0.13f, 0.66f, 0.13f, 0.66f, 0.026f, Palettes.SKIN_FAR)
            }
            Facing.THREE_QUARTER -> {
                drawEye(-0.20f, 0.16f, 0.15f, 0.25f, 0.03f)
                drawEye(0.35f, 0.16f, 0.18f, 0.26f, 0.03f)
                circle(0.16f, 0.46f, 0.048f, Palettes.SKIN_FAR)
                lineCrease(0.03f, 0.66f, 0.25f, 0.65f, 0.026f, Palettes.SKIN_FAR)
            }
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> {
                drawEye(0.38f, 0.15f, 0.15f, 0.25f, 0.04f)
                lineCrease(0.42f, 0.60f, 0.57f, 0.59f, 0.026f, Palettes.SKIN_FAR)
            }
        }

        // 3. Angular faceted silver-slate hair (breaks up the round bowling-ball dome!)
        when (effectiveFacing) {
            Facing.FRONT, Facing.THREE_QUARTER -> {
                // Faceted angular crown silhouette
                quad(-0.88f, -0.34f, -0.58f, -0.92f, 0.58f, -0.92f, 0.88f, -0.34f, Palettes.HAIR_DARK)
                quad(-0.84f, -0.38f, -0.54f, -0.88f, 0.52f, -0.88f, 0.82f, -0.38f, Palettes.HAIR_MID)
                // Flat angular crown crest + slight cowlick peak
                quad(-0.56f, -0.90f, 0.02f, -1.04f, 0.56f, -0.88f, 0.36f, -0.62f, Palettes.HAIR_MID)
                tri(-0.22f, -0.94f, 0.04f, -0.96f, -0.36f, -1.14f, Palettes.HAIR_MID)
                tri(0.08f, -0.94f, 0.32f, -0.88f, 0.24f, -1.10f, Palettes.HAIR_HI)

                // Side hair spikes framing ears
                tri(-0.92f, -0.44f, -0.64f, -0.14f, -0.84f, 0.26f, Palettes.HAIR_DARK)
                tri(-0.86f, -0.46f, -0.58f, -0.12f, -0.76f, 0.20f, Palettes.HAIR_MID)
                tri(0.92f, -0.44f, 0.64f, -0.14f, 0.84f, 0.26f, Palettes.HAIR_DARK)
                tri(0.86f, -0.46f, 0.58f, -0.12f, 0.76f, 0.20f, Palettes.HAIR_MID)

                // Crisp angular top-left sheen facets
                quad(-0.54f, -0.72f, -0.16f, -0.84f, 0.14f, -0.66f, -0.36f, -0.56f, Palettes.HAIR_HI)
                tri(0.06f, -0.82f, 0.38f, -0.78f, 0.24f, -0.62f, Palettes.HAIR_HI)

                // Layered bangs framing the brow
                tri(-0.80f, -0.44f, -0.44f, -0.42f, -0.68f, 0.12f, Palettes.HAIR_DARK)
                tri(-0.74f, -0.46f, -0.38f, -0.46f, -0.62f, 0.08f, Palettes.HAIR_MID)
                tri(-0.48f, -0.48f, -0.12f, -0.48f, -0.26f, 0.02f, Palettes.HAIR_MID)
                tri(-0.44f, -0.52f, -0.20f, -0.52f, -0.28f, -0.14f, Palettes.HAIR_HI)
                tri(-0.18f, -0.50f, 0.20f, -0.50f, -0.04f, 0.10f, Palettes.HAIR_MID)
                tri(-0.12f, -0.52f, 0.12f, -0.52f, -0.02f, -0.10f, Palettes.HAIR_HI)
                tri(0.14f, -0.48f, 0.52f, -0.48f, 0.32f, 0.00f, Palettes.HAIR_MID)
                tri(0.42f, -0.44f, 0.78f, -0.42f, 0.64f, 0.12f, Palettes.HAIR_DARK)
                tri(0.42f, -0.46f, 0.70f, -0.44f, 0.54f, 0.04f, Palettes.HAIR_MID)

                // Subtle cool slate lock creases
                lineCrease(-0.46f, -0.46f, -0.58f, -0.04f, 0.020f, Palettes.HAIR_DARK)
                lineCrease(-0.16f, -0.46f, -0.24f, -0.06f, 0.020f, Palettes.HAIR_DARK)
                lineCrease(0.16f, -0.44f, 0.06f, -0.02f, 0.020f, Palettes.HAIR_DARK)
                lineCrease(0.44f, -0.40f, 0.38f, -0.06f, 0.020f, Palettes.HAIR_DARK)
            }

            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> {
                // Solid angular crown + full back-skull fill (zero bald gap!)
                quad(-0.92f, -0.22f, -0.60f, -0.92f, 0.50f, -0.90f, 0.72f, -0.34f, Palettes.HAIR_DARK)
                quad(-0.92f, -0.38f, -0.20f, -0.52f, -0.10f, 0.18f, -0.88f, 0.24f, Palettes.HAIR_DARK)
                quad(-0.84f, -0.30f, -0.54f, -0.88f, 0.44f, -0.86f, 0.66f, -0.36f, Palettes.HAIR_MID)
                quad(-0.84f, -0.36f, -0.22f, -0.48f, -0.14f, 0.12f, -0.80f, 0.18f, Palettes.HAIR_MID)
                tri(-1.02f, -0.18f, -0.36f, -0.18f, -0.94f, 0.52f, Palettes.HAIR_DARK)
                tri(-0.96f, -0.24f, -0.40f, -0.18f, -0.86f, 0.42f, Palettes.HAIR_MID)
                tri(-0.84f, 0.14f, -0.34f, 0.14f, -0.74f, 0.62f, Palettes.HAIR_DARK)

                quad(-0.56f, -0.74f, -0.06f, -0.84f, 0.24f, -0.66f, -0.34f, -0.56f, Palettes.HAIR_HI)
                tri(-0.14f, -0.22f, 0.10f, -0.22f, 0.00f, 0.42f, Palettes.HAIR_DARK)
                tri(-0.10f, -0.24f, 0.08f, -0.24f, -0.01f, 0.34f, Palettes.HAIR_MID)

                tri(0.06f, -0.58f, 0.64f, -0.46f, 0.70f, 0.02f, Palettes.HAIR_MID)
                tri(0.28f, -0.50f, 0.72f, -0.36f, 0.82f, 0.06f, Palettes.HAIR_DARK)
                tri(0.18f, -0.58f, 0.62f, -0.44f, 0.56f, -0.06f, Palettes.HAIR_HI)
                lineCrease(0.24f, -0.46f, 0.42f, -0.08f, 0.020f, Palettes.HAIR_DARK)
                lineCrease(-0.04f, -0.44f, 0.02f, 0.06f, 0.020f, Palettes.HAIR_DARK)

                tri(-0.34f, -0.90f, -0.06f, -0.92f, -0.42f, -1.10f, Palettes.HAIR_MID)
                tri(0.02f, -0.90f, 0.26f, -0.86f, 0.22f, -1.08f, Palettes.HAIR_HI)
            }
        }
    }

    private fun recolorTriangleClipped(
        canvas: SpriteCanvas,
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        matchSlot: Int,
        newSlot: Int,
        partId: Byte
    ) {
        val minX = max(0, kotlin.math.floor(min(x0, min(x1, x2))).toInt())
        val maxX = min(canvas.width - 1, ceil(max(x0, max(x1, x2))).toInt())
        val minY = max(0, kotlin.math.floor(min(y0, min(y1, y2))).toInt())
        val maxY = min(canvas.height - 1, ceil(max(y0, max(y1, y2))).toInt())
        val area = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0)
        if (area == 0f) return

        for (py in minY..maxY) {
            val fy = py + 0.5f
            val row = py * canvas.width
            for (px in minX..maxX) {
                val idx = row + px
                if (canvas.partIds[idx] != partId || canvas.colorSlots[idx] != matchSlot) continue
                val fx = px + 0.5f
                val w0 = (x1 - x0) * (fy - y0) - (y1 - y0) * (fx - x0)
                val w1 = (x2 - x1) * (fy - y1) - (y2 - y1) * (fx - x1)
                val w2 = (x0 - x2) * (fy - y2) - (y0 - y2) * (fx - x2)
                val inside = if (area > 0f) {
                    w0 >= 0f && w1 >= 0f && w2 >= 0f
                } else {
                    w0 <= 0f && w1 <= 0f && w2 <= 0f
                }
                if (inside) {
                    canvas.colorSlots[idx] = newSlot
                }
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
        val maxR = ceil(max(rx, ry)).toInt() + 1
        val minX = max(0, cx.roundToInt() - maxR)
        val maxX = min(canvas.width - 1, cx.roundToInt() + maxR)
        val minY = max(0, cy.roundToInt() - maxR)
        val maxY = min(canvas.height - 1, cy.roundToInt() + maxR)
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
