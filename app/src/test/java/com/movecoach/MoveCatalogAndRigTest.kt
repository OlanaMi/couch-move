package com.movecoach

import com.movecoach.core.MoveCatalog
import com.movecoach.render.BitmapFonts
import com.movecoach.render.CoachRenderer
import com.movecoach.rig.MoveChoreographies
import com.movecoach.rig.PoseEvaluator
import com.movecoach.rig.StageProp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveCatalogAndRigTest {

    @Test
    fun catalogHas28UniqueMovesWithValidChoreographiesAndTextBounds() {
        assertEquals(28, MoveCatalog.ALL.size)
        val ids = MoveCatalog.ALL.map { it.id }.toSet()
        assertEquals(MoveCatalog.ALL.size, ids.size)

        for (move in MoveCatalog.ALL) {
            val choreo = MoveChoreographies.BY_ID[move.choreographyId]
            assertNotNull("Missing choreography for ${move.id}", choreo)
            assertTrue("Title too long for ${move.id}: ${move.name}", move.name.length <= 22)
            assertTrue("Cue too long for ${move.id}: ${move.cue}", move.cue.length <= 46)
            assertTrue("Title width overflow for ${move.id}", BitmapFonts.measure(move.name) <= 164)
            val lines = BitmapFonts.wrapLines(move.cue, maxWidthPx = 164, scale = 1, maxLines = 4)
            assertTrue(
                "Cue wraps to ${lines.size} lines for ${move.id}: '${move.cue}' -> $lines",
                lines.size <= 2
            )
            for (line in lines) {
                assertTrue(
                    "Wrapped cue line overflow for ${move.id}: '$line'",
                    BitmapFonts.measure(line) <= 164
                )
            }
        }
    }

    @Test
    fun allMovesStayWithinMinimumPortraitStageBoundsAt24Fps() {
        val stageTop = CoachRenderer.HEADER_H + 1
        val stageBottom = CoachRenderer.MIN_VIRTUAL_HEIGHT - CoachRenderer.DECK_H - 1
        val groundY = (stageBottom - 16).toFloat()
        val cx = CoachRenderer.VIRTUAL_WIDTH / 2f

        val allIds = MoveCatalog.ALL.map { it.choreographyId } + listOf("idle_breathe", "celebrate")
        for (id in allIds) {
            val choreo = MoveChoreographies.get(id)
            val samples = (choreo.cycleSec * 24f).toInt().coerceAtLeast(16)
            for (mirrored in listOf(false, true)) {
                val rigCx = if (choreo.prop == StageProp.WALL || choreo.prop == StageProp.DESK) {
                    if (mirrored) cx + 10f else cx - 10f
                } else {
                    cx
                }
                for (i in 0..samples) {
                    val u = i.toFloat() / samples.toFloat()
                    val (pose, arrow) = PoseEvaluator.sample(choreo, u, mirrored)
                    val skel = PoseEvaluator.evaluate(pose, rigCx, groundY, arrow, scale = 1f)
                    for ((jointId, v) in skel.joints) {
                        assertTrue("NaN joint $jointId in $id", v.x.isFinite() && v.y.isFinite())
                    }
                    assertTrue(
                        "$id (mirror=$mirrored u=$u) left clip: minX=${skel.minX}",
                        skel.minX >= 0f
                    )
                    assertTrue(
                        "$id (mirror=$mirrored u=$u) right clip: maxX=${skel.maxX}",
                        skel.maxX <= CoachRenderer.VIRTUAL_WIDTH.toFloat()
                    )
                    assertTrue(
                        "$id (mirror=$mirrored u=$u) top clip: minY=${skel.minY} stageTop=$stageTop",
                        skel.minY >= stageTop.toFloat()
                    )
                    assertTrue(
                        "$id (mirror=$mirrored u=$u) bottom clip: maxY=${skel.maxY} stageBottom=$stageBottom",
                        skel.maxY <= stageBottom.toFloat()
                    )
                    if (pose.autoGroundPin) {
                        val lowest = maxOf(
                            skel.lFootTip.y,
                            skel.rFootTip.y,
                            skel.joints.values.maxOf { it.y }
                        )
                        assertEquals(
                            "$id (mirror=$mirrored u=$u) ground pin mismatch",
                            groundY - 2.5f,
                            lowest,
                            0.5f
                        )
                    }
                }
            }
        }
    }
}
