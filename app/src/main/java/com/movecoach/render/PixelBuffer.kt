package com.movecoach.render

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin integer pixel framebuffer (ARGB_8888).
 * Guarantees crisp nearest-neighbor pixel art with bounds-checked clipping.
 */
class PixelBuffer(
    val width: Int,
    val height: Int
) {
    val pixels: IntArray = IntArray(width * height)

    fun clear(argb: Int) {
        pixels.fill(argb)
    }

    fun setPixel(x: Int, y: Int, argb: Int) {
        if (x < 0 || x >= width || y < 0 || y >= height) return
        if ((argb ushr 24) == 0) return
        pixels[y * width + x] = argb
    }

    fun getPixel(x: Int, y: Int): Int {
        if (x < 0 || x >= width || y < 0 || y >= height) return 0
        return pixels[y * width + x]
    }

    fun fillRect(x: Int, y: Int, w: Int, h: Int, argb: Int) {
        if (w <= 0 || h <= 0 || (argb ushr 24) == 0) return
        val x0 = x.coerceAtLeast(0)
        val y0 = y.coerceAtLeast(0)
        val x1 = (x + w).coerceAtMost(width)
        val y1 = (y + h).coerceAtMost(height)
        if (x0 >= x1 || y0 >= y1) return
        for (row in y0 until y1) {
            val rowOffset = row * width
            for (col in x0 until x1) {
                pixels[rowOffset + col] = argb
            }
        }
    }

    fun strokeRect(x: Int, y: Int, w: Int, h: Int, argb: Int) {
        if (w <= 0 || h <= 0) return
        fillRect(x, y, w, 1, argb)
        fillRect(x, y + h - 1, w, 1, argb)
        fillRect(x, y, 1, h, argb)
        fillRect(x + w - 1, y, 1, h, argb)
    }

    fun drawLine(x0: Int, y0: Int, x1: Int, y1: Int, argb: Int) {
        if ((argb ushr 24) == 0) return
        var cx = x0
        var cy = y0
        val dx = abs(x1 - x0)
        val dy = -abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            setPixel(cx, cy, argb)
            if (cx == x1 && cy == y1) break
            val e2 = 2 * err
            if (e2 >= dy) {
                err += dy
                cx += sx
            }
            if (e2 <= dx) {
                err += dx
                cy += sy
            }
        }
    }

    fun drawCircleFilled(cx: Int, cy: Int, radius: Float, argb: Int) {
        if (radius < 0f || (argb ushr 24) == 0) return
        val r2 = radius * radius
        val minX = max(0, floor(cx - radius).toInt())
        val maxX = min(width - 1, ceil(cx + radius).toInt())
        val minY = max(0, floor(cy - radius).toInt())
        val maxY = min(height - 1, ceil(cy + radius).toInt())
        for (py in minY..maxY) {
            val dy = py - cy
            val rowOff = py * width
            for (px in minX..maxX) {
                val dx = px - cx
                if (dx * dx + dy * dy <= r2) {
                    pixels[rowOff + px] = argb
                }
            }
        }
    }

    fun drawCircleStroke(cx: Int, cy: Int, radius: Float, argb: Int) {
        if (radius < 0.5f || (argb ushr 24) == 0) return
        val steps = max(12, (radius * 8f).roundToInt())
        for (i in 0 until steps) {
            val a = (2.0 * Math.PI * i) / steps
            val px = (cx + Math.cos(a) * radius).roundToInt()
            val py = (cy + Math.sin(a) * radius).roundToInt()
            setPixel(px, py, argb)
        }
    }

    /**
     * Draws a crisp rounded thick segment (capsule) with integer rasterization.
     */
    fun drawCapsule(x0: Float, y0: Float, x1: Float, y1: Float, radius: Float, argb: Int) {
        if ((argb ushr 24) == 0 || radius <= 0f) return
        val vx = x1 - x0
        val vy = y1 - y0
        val lenSq = vx * vx + vy * vy
        val r2 = radius * radius
        val pad = ceil(radius).toInt() + 1
        val minX = max(0, floor(min(x0, x1)).toInt() - pad)
        val maxX = min(width - 1, ceil(max(x0, x1)).toInt() + pad)
        val minY = max(0, floor(min(y0, y1)).toInt() - pad)
        val maxY = min(height - 1, ceil(max(y0, y1)).toInt() + pad)

        for (py in minY..maxY) {
            val rowOff = py * width
            val fy = py.toFloat()
            for (px in minX..maxX) {
                val fx = px.toFloat()
                val distSq = if (lenSq <= 1e-4f) {
                    val dx = fx - x0
                    val dy = fy - y0
                    dx * dx + dy * dy
                } else {
                    val t = (((fx - x0) * vx + (fy - y0) * vy) / lenSq).coerceIn(0f, 1f)
                    val cx = x0 + t * vx
                    val cy = y0 + t * vy
                    val dx = fx - cx
                    val dy = fy - cy
                    dx * dx + dy * dy
                }
                if (distSq <= r2) {
                    pixels[rowOff + px] = argb
                }
            }
        }
    }

    fun fillRoundedRect(x: Int, y: Int, w: Int, h: Int, argb: Int) {
        if (w < 3 || h < 3) {
            fillRect(x, y, w, h, argb)
            return
        }
        fillRect(x + 1, y, w - 2, h, argb)
        fillRect(x, y + 1, 1, h - 2, argb)
        fillRect(x + w - 1, y + 1, 1, h - 2, argb)
    }

    fun distance(x0: Float, y0: Float, x1: Float, y1: Float): Float = hypot(x1 - x0, y1 - y0)
}
