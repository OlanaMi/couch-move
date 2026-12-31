package com.movecoach.render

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
 * Low-resolution indexed pixel-art sprite canvas with per-pixel [partIds] tracking.
 *
 * After rasterizing straight-edged quads and handcrafted ASCII sprites onto this grid,
 * [applyMorphologicalOutline] computes:
 * - Material-aware 4-connected exterior outlines (warm brown on skin, dark slate on hair,
 *   deep charcoal on clothes/shoes).
 * - Selective internal seam lines only between non-adjacent overlapping body parts
 *   (zero ball-joint rings inside arms, legs, or waist!).
 *
 * Finally [blitScaled] upscales every art-pixel by an exact integer factor onto [PixelBuffer].
 */
class SpriteCanvas(
    val width: Int,
    val height: Int
) {
    val colorSlots = IntArray(width * height)
    val partIds = ByteArray(width * height)

    fun clear() {
        colorSlots.fill(0)
        partIds.fill(PART_NONE)
    }

    fun setPixel(x: Int, y: Int, slot: Int, partId: Byte) {
        if (slot == 0 || x < 0 || x >= width || y < 0 || y >= height) return
        val idx = y * width + x
        colorSlots[idx] = slot
        partIds[idx] = partId
    }

    fun fillRect(x: Int, y: Int, w: Int, h: Int, slot: Int, partId: Byte) {
        if (slot == 0 || w <= 0 || h <= 0) return
        val x0 = x.coerceAtLeast(0)
        val y0 = y.coerceAtLeast(0)
        val x1 = (x + w).coerceAtMost(width)
        val y1 = (y + h).coerceAtMost(height)
        for (py in y0 until y1) {
            val row = py * width
            for (px in x0 until x1) {
                colorSlots[row + px] = slot
                partIds[row + px] = partId
            }
        }
    }

    fun fillCircle(cx: Float, cy: Float, radius: Float, slot: Int, partId: Byte) {
        if (slot == 0 || radius <= 0f) return
        val r2 = radius * radius
        val minX = max(0, floor(cx - radius).toInt())
        val maxX = min(width - 1, ceil(cx + radius).toInt())
        val minY = max(0, floor(cy - radius).toInt())
        val maxY = min(height - 1, ceil(cy + radius).toInt())
        for (py in minY..maxY) {
            val dy = py - cy
            val row = py * width
            for (px in minX..maxX) {
                val dx = px - cx
                if (dx * dx + dy * dy <= r2) {
                    colorSlots[row + px] = slot
                    partIds[row + px] = partId
                }
            }
        }
    }

    fun fillTriangle(
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        slot: Int,
        partId: Byte
    ) {
        if (slot == 0) return
        val minX = max(0, floor(min(x0, min(x1, x2))).toInt())
        val maxX = min(width - 1, ceil(max(x0, max(x1, x2))).toInt())
        val minY = max(0, floor(min(y0, min(y1, y2))).toInt())
        val maxY = min(height - 1, ceil(max(y0, max(y1, y2))).toInt())
        val area = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0)
        if (area == 0f) return

        for (py in minY..maxY) {
            val fy = py + 0.5f
            val row = py * width
            for (px in minX..maxX) {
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
                    colorSlots[row + px] = slot
                    partIds[row + px] = partId
                }
            }
        }
    }

    fun fillQuad(
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        slot: Int,
        partId: Byte
    ) {
        fillTriangle(x0, y0, x1, y1, x2, y2, slot, partId)
        fillTriangle(x0, y0, x2, y2, x3, y3, slot, partId)
    }

    /**
     * Draws a rectangle centered at `(cx, cy)` oriented along unit axis `(dirX, dirY)`.
     * Ensures jacket hems, plackets, and pockets rotate cleanly with the torso!
     */
    fun drawOrientedRect(
        cx: Float,
        cy: Float,
        dirX: Float,
        dirY: Float,
        halfW: Float,
        halfH: Float,
        slot: Int,
        partId: Byte
    ) {
        val len = hypot(dirX, dirY).coerceAtLeast(0.001f)
        val ux = dirX / len
        val uy = dirY / len
        val px = -uy
        val py = ux
        val wx = px * halfW
        val wy = py * halfW
        val hx = ux * halfH
        val hy = uy * halfH
        fillQuad(
            cx - wx - hx, cy - wy - hy,
            cx + wx - hx, cy + wy - hy,
            cx + wx + hx, cy + wy + hy,
            cx - wx + hx, cy - wy + hy,
            slot, partId
        )
    }

    /**
     * Crisp straight-sided tapered limb quad with 1-art-px directional light/shadow edges.
     */
    fun drawLimbQuad(
        ax: Float, ay: Float,
        bx: Float, by: Float,
        halfWStart: Float,
        halfWEnd: Float,
        fillSlot: Int,
        hiSlot: Int,
        shadowSlot: Int,
        partId: Byte,
        capStart: Boolean = false,
        capEnd: Boolean = true
    ) {
        val dx = bx - ax
        val dy = by - ay
        val len = hypot(dx, dy).coerceAtLeast(0.001f)
        // Normal pointing roughly top-left for consistent RPG lighting
        var nx = -dy / len
        var ny = dx / len
        if (nx + ny > 0f) {
            nx = -nx
            ny = -ny
        }

        val lx0 = ax + nx * halfWStart
        val ly0 = ay + ny * halfWStart
        val rx0 = ax - nx * halfWStart
        val ry0 = ay - ny * halfWStart
        val lx1 = bx + nx * halfWEnd
        val ly1 = by + ny * halfWEnd
        val rx1 = bx - nx * halfWEnd
        val ry1 = by - ny * halfWEnd

        if (capStart) fillCircle(ax, ay, halfWStart * 0.92f, fillSlot, partId)
        if (capEnd) fillCircle(bx, by, halfWEnd * 0.92f, fillSlot, partId)

        fillQuad(lx0, ly0, rx0, ry0, rx1, ry1, lx1, ly1, fillSlot, partId)

        // Subtle 1px light edge (top-left) and shadow edge (bottom-right)
        if (hiSlot != 0 && halfWStart >= 1.5f) {
            val h0x = ax + nx * max(0f, halfWStart - 1.1f)
            val h0y = ay + ny * max(0f, halfWStart - 1.1f)
            val h1x = bx + nx * max(0f, halfWEnd - 1.1f)
            val h1y = by + ny * max(0f, halfWEnd - 1.1f)
            fillQuad(lx0, ly0, h0x, h0y, h1x, h1y, lx1, ly1, hiSlot, partId)
        }
        if (shadowSlot != 0 && halfWStart >= 1.5f) {
            val s0x = ax - nx * max(0f, halfWStart - 1.1f)
            val s0y = ay - ny * max(0f, halfWStart - 1.1f)
            val s1x = bx - nx * max(0f, halfWEnd - 1.1f)
            val s1y = by - ny * max(0f, halfWEnd - 1.1f)
            fillQuad(s0x, s0y, rx0, ry0, rx1, ry1, s1x, s1y, shadowSlot, partId)
        }
    }

    /**
     * Stamps an ASCII art sprite centered at `(centerX, centerY)` with nearest-neighbor sampling.
     */
    fun stampSprite(
        rows: List<String>,
        legend: Map<Char, Int>,
        centerX: Float,
        centerY: Float,
        partId: Byte,
        flipX: Boolean = false,
        rotateDeg: Float = 0f
    ) {
        if (rows.isEmpty()) return
        val sw = rows[0].length
        val sh = rows.size
        val halfW = sw * 0.5f
        val halfH = sh * 0.5f

        val doRotate = kotlin.math.abs(rotateDeg) >= 8f
        if (!doRotate) {
            val ox = (centerX - halfW).roundToInt()
            val oy = (centerY - halfH).roundToInt()
            for (sy in 0 until sh) {
                val row = rows[sy]
                for (sx in 0 until sw) {
                    val ch = row[if (flipX) sw - 1 - sx else sx]
                    val slot = legend[ch] ?: 0
                    if (slot != 0) {
                        setPixel(ox + sx, oy + sy, slot, partId)
                    }
                }
            }
            return
        }

        val rad = rotateDeg * (PI / 180.0)
        val c = cos(-rad).toFloat()
        val s = sin(-rad).toFloat()
        val maxR = ceil(hypot(halfW, halfH)).toInt() + 1
        val cxInt = centerX.roundToInt()
        val cyInt = centerY.roundToInt()

        for (dy in -maxR..maxR) {
            for (dx in -maxR..maxR) {
                val lx = dx * c - dy * s + halfW
                val ly = dx * s + dy * c + halfH
                val sx0 = floor(lx).toInt()
                val sy0 = floor(ly).toInt()
                if (sx0 in 0 until sw && sy0 in 0 until sh) {
                    val ch = rows[sy0][if (flipX) sw - 1 - sx0 else sx0]
                    val slot = legend[ch] ?: 0
                    if (slot != 0) {
                        setPixel(cxInt + dx, cyInt + dy, slot, partId)
                    }
                }
            }
        }
    }

    /**
     * Generates a crisp 1-art-pixel material-aware exterior outline (sel-out)
     * plus selective internal seam lines where non-adjacent foreground parts overlap.
     */
    fun applyMorphologicalOutline() {
        val outSlots = colorSlots.copyOf()
        val outParts = partIds.copyOf()
        val dirs = arrayOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)

        // Pass 1: 4-connected exterior sel-out outline
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (colorSlots[idx] != 0) continue
                var bestNeighborSlot = 0
                for ((dx, dy) in dirs) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx in 0 until width && ny in 0 until height) {
                        val ns = colorSlots[ny * width + nx]
                        if (ns != 0) {
                            bestNeighborSlot = ns
                            break
                        }
                    }
                }
                if (bestNeighborSlot != 0) {
                    outSlots[idx] = outlineSlotFor(bestNeighborSlot)
                    outParts[idx] = PART_OUTLINE
                }
            }
        }

        // Pass 2: Selective internal seam lines between overlapping non-adjacent parts
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                val myPart = partIds[idx]
                if (myPart == PART_NONE || myPart == PART_OUTLINE) continue
                val mySlot = colorSlots[idx]
                if (mySlot == Palettes.OUTLINE || mySlot == Palettes.SKIN_OUTLINE || mySlot == Palettes.HAIR_OUTLINE) continue

                var drawSeam = false
                for ((dx, dy) in dirs) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx in 0 until width && ny in 0 until height) {
                        val nPart = partIds[ny * width + nx]
                        if (nPart != PART_NONE && nPart != PART_OUTLINE && nPart < myPart && needsSeam(myPart, nPart)) {
                            drawSeam = true
                            break
                        }
                    }
                }
                if (drawSeam) {
                    outSlots[idx] = outlineSlotFor(mySlot)
                }
            }
        }

        outSlots.copyInto(colorSlots)
        outParts.copyInto(partIds)
    }

    /**
     * Counts exterior outline pixels (used by unit tests to confirm sel-out runs).
     */
    fun countOutlinePixels(): Int {
        var n = 0
        for (i in partIds.indices) {
            if (partIds[i] == PART_OUTLINE) n++
        }
        return n
    }

    /**
     * Blits this art-pixel grid to [dst] using exact integer [intScale] x [intScale] blocks.
     * Fast path for `intScale == 2` writes directly into [PixelBuffer.pixels].
     */
    fun blitScaled(
        dst: PixelBuffer,
        originX: Int,
        originY: Int,
        intScale: Int,
        palette: Palette,
        halftoneGhost: Boolean = false
    ) {
        val ghostArgb = palette.colorAt(Palettes.GHOST_FILL)
        if (intScale == 2 && !halftoneGhost) {
            val dw = dst.width
            val dh = dst.height
            val out = dst.pixels
            for (y in 0 until height) {
                val py = originY + (y shl 1)
                if (py + 1 < 0 || py >= dh) continue
                val row = y * width
                val r0 = py * dw
                val r1 = r0 + dw
                val draw0 = py >= 0
                val draw1 = py + 1 < dh
                for (x in 0 until width) {
                    val slot = colorSlots[row + x]
                    if (slot == 0) continue
                    val px = originX + (x shl 1)
                    if (px + 1 < 0 || px >= dw) continue
                    val argb = palette.colorAt(slot)
                    val p0 = px >= 0
                    val p1 = px + 1 < dw
                    if (draw0) {
                        if (p0) out[r0 + px] = argb
                        if (p1) out[r0 + px + 1] = argb
                    }
                    if (draw1) {
                        if (p0) out[r1 + px] = argb
                        if (p1) out[r1 + px + 1] = argb
                    }
                }
            }
            return
        }

        for (y in 0 until height) {
            val row = y * width
            val py = originY + y * intScale
            if (py + intScale <= 0 || py >= dst.height) continue
            for (x in 0 until width) {
                val slot = colorSlots[row + x]
                if (slot == 0) continue
                val px = originX + x * intScale
                if (px + intScale <= 0 || px >= dst.width) continue
                if (halftoneGhost) {
                    if (((x + y) and 1) == 0) {
                        dst.fillRect(px, py, intScale, intScale, ghostArgb)
                    }
                } else {
                    dst.fillRect(px, py, intScale, intScale, palette.colorAt(slot))
                }
            }
        }
    }

    private fun needsSeam(fg: Byte, bg: Byte): Boolean = when {
        fg == PART_NEAR_ARM && (bg == PART_TORSO || bg == PART_HEAD || bg == PART_FAR_LEG || bg == PART_NEAR_LEG) -> true
        fg == PART_HEAD && (bg == PART_TORSO || bg == PART_FAR_ARM) -> true
        fg == PART_NEAR_LEG && bg == PART_FAR_LEG -> true
        else -> false
    }

    private fun outlineSlotFor(neighborSlot: Int): Int = when (neighborSlot) {
        Palettes.SKIN_HI, Palettes.SKIN_NEAR, Palettes.SKIN_FAR,
        Palettes.EYE_IRIS, Palettes.EYE_GLINT -> Palettes.SKIN_OUTLINE
        Palettes.HAIR_HI, Palettes.HAIR_MID, Palettes.HAIR_DARK -> Palettes.HAIR_OUTLINE
        else -> Palettes.OUTLINE
    }

    companion object {
        const val PART_NONE: Byte = 0
        const val PART_FAR_ARM: Byte = 1
        const val PART_FAR_LEG: Byte = 2
        const val PART_TORSO: Byte = 3
        const val PART_NEAR_LEG: Byte = 4
        const val PART_HEAD: Byte = 5
        const val PART_NEAR_ARM: Byte = 6
        const val PART_OUTLINE: Byte = 7
    }
}
