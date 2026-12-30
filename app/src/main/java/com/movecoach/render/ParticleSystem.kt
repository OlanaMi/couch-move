package com.movecoach.render

import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class ParticleSystem {
    private data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float,
        var maxLife: Float,
        val paletteSlot: Int,
        val size: Int
    )

    private val particles = mutableListOf<Particle>()
    private var seed = 0x1F2E3D4C

    fun spawnCelebrationBurst(cx: Float, cy: Float) {
        val slots = intArrayOf(Palettes.ACCENT_MOVE, Palettes.ACCENT_FOCUS, Palettes.TEXT_PRI)
        for (i in 0 until 20) {
            val angle = (2.0 * Math.PI * i) / 20.0 + nextUnit() * 0.25
            val speed = 22f + nextUnit() * 38f
            val slot = slots[i % slots.size]
            particles.add(
                Particle(
                    x = cx,
                    y = cy,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed - 18f).toFloat(),
                    life = 0f,
                    maxLife = 0.8f + nextUnit() * 0.7f,
                    paletteSlot = slot,
                    size = if (i % 3 == 0) 2 else 1
                )
            )
        }
    }

    fun update(dtSec: Float) {
        val dt = dtSec.coerceIn(0f, 0.25f)
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life += dt
            if (p.life >= p.maxLife) {
                it.remove()
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 45f * dt
            p.vx *= 0.985f
        }
    }

    fun render(buf: PixelBuffer, palette: Palette) {
        for (p in particles) {
            val color = palette.colorAt(p.paletteSlot)
            buf.fillRect(p.x.roundToInt(), p.y.roundToInt(), p.size, p.size, color)
        }
    }

    fun clear() {
        particles.clear()
    }

    private fun nextUnit(): Float {
        var x = seed
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        seed = x
        return ((x.toLong() and 0x7FFF_FFFFL).toDouble() / 0x7FFF_FFFFL.toDouble()).toFloat()
    }
}
