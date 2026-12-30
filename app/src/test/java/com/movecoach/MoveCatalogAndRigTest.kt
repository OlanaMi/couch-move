package com.movecoach

import com.movecoach.core.MoveCatalog
import com.movecoach.render.BitmapFonts
import com.movecoach.render.CoachRenderer
import com.movecoach.render.Palettes
import com.movecoach.render.PixelHeadRenderer
import com.movecoach.render.RigRasterizer
import com.movecoach.render.SpriteCanvas
import com.movecoach.rig.Facing
import com.movecoach.rig.MoveChoreographies
import com.movecoach.rig.PoseEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveCatalogAndRigTest {

    @Test
    fun catalogHas28UniqueMovesWithValidChoreographiesAndScale2TextBounds() {
        assertEquals(28, MoveCatalog.ALL.size)
        val ids = MoveCatalog.ALL.map { it.id }.toSet()
        assertEquals(MoveCatalog.ALL.size, ids.size)

        for (move in MoveCatalog.ALL) {
            val choreo = MoveChoreographies.BY_ID[move.choreographyId]
            assertNotNull("Missing choreography for ${move.id}", choreo)
            assertTrue("Title too long for ${move.id}: ${move.name}", move.name.length <= 22)
            assertTrue("Cue too long for ${move.id}: ${move.cue}", move.cue.length <= 46)
            assertTrue(
                "Title width overflow at scale=2 for ${move.id}: ${BitmapFonts.measure(move.name, 2)}",
                BitmapFonts.measure(move.name, 2) <= 332
            )
            val lines = BitmapFonts.wrapLines(move.cue, maxWidthPx = 332, scale = 2, maxLines = 4)
            assertTrue(
                "Cue wraps to ${lines.size} lines at scale=2 for ${move.id}: '${move.cue}' -> $lines",
                lines.size <= 2
            )
            for (line in lines) {
                assertTrue(
                    "Wrapped cue line overflow at scale=2 for ${move.id}: '$line'",
                    BitmapFonts.measure(line, 2) <= 332
                )
            }
        }
    }

    @Test
    fun allMovesAutoFitAndStayWithinComicPanelBoundsAtBothHeights() {
        val allIds = MoveCatalog.ALL.map { it.choreographyId } + listOf("idle_breathe", "celebrate")
        val panelX = CoachRenderer.PANEL_MARGIN_X
        val panelW = CoachRenderer.VIRTUAL_WIDTH - CoachRenderer.PANEL_MARGIN_X * 2
        val cx = CoachRenderer.VIRTUAL_WIDTH / 2f

        for (virtualH in listOf(CoachRenderer.MIN_VIRTUAL_HEIGHT, CoachRenderer.MAX_VIRTUAL_HEIGHT)) {
            val stageTop = CoachRenderer.HEADER_H + 1
            val stageBottom = virtualH - CoachRenderer.DECK_H - 1
            val panelTop = stageTop + CoachRenderer.PANEL_MARGIN_TOP
            val panelBottom = stageBottom - CoachRenderer.PANEL_MARGIN_BOTTOM
            val groundY = (panelBottom - CoachRenderer.GROUND_INSET).toFloat()
            val availW = (panelW - 20).toFloat()
            val availH = groundY - (panelTop + CoachRenderer.CAPTION_CLEARANCE)

            for (id in allIds) {
                val choreo = MoveChoreographies.get(id)
                val samples = (choreo.cycleSec * 15f).toInt().coerceAtLeast(16)
                for (mirrored in listOf(false, true)) {
                    val fit = PoseEvaluator.computeFitTransform(choreo, availW, availH, mirrored)
                    val rigCx = cx + fit.centerOffsetX
                    var uMinX = Float.POSITIVE_INFINITY
                    var uMaxX = Float.NEGATIVE_INFINITY
                    var uMinY = Float.POSITIVE_INFINITY
                    var uMaxY = Float.NEGATIVE_INFINITY

                    for (i in 0..samples) {
                        val u = i.toFloat() / samples.toFloat()
                        val sample = PoseEvaluator.sampleComic(choreo, u, mirrored)
                        val skel = PoseEvaluator.evaluate(sample.pose, rigCx, groundY, sample.cueArrow, scale = fit.scale)
                        for ((jointId, v) in skel.joints) {
                            assertTrue("NaN joint $jointId in $id", v.x.isFinite() && v.y.isFinite())
                        }
                        uMinX = minOf(uMinX, skel.minX)
                        uMaxX = maxOf(uMaxX, skel.maxX)
                        uMinY = minOf(uMinY, skel.minY)
                        uMaxY = maxOf(uMaxY, skel.maxY)

                        assertTrue(
                            "$id (H=$virtualH mirror=$mirrored u=$u) left clip: minX=${skel.minX} panelX=$panelX",
                            skel.minX >= panelX - 2f
                        )
                        assertTrue(
                            "$id (H=$virtualH mirror=$mirrored u=$u) right clip: maxX=${skel.maxX} panelR=${panelX + panelW}",
                            skel.maxX <= (panelX + panelW) + 2f
                        )
                        assertTrue(
                            "$id (H=$virtualH mirror=$mirrored u=$u) top clip: minY=${skel.minY} panelTop=$panelTop",
                            skel.minY >= panelTop.toFloat()
                        )
                        assertTrue(
                            "$id (H=$virtualH mirror=$mirrored u=$u) bottom clip: maxY=${skel.maxY} panelBottom=$panelBottom",
                            skel.maxY <= panelBottom.toFloat()
                        )
                        if (sample.pose.autoGroundPin) {
                            val lowest = maxOf(
                                skel.lFootTip.y,
                                skel.rFootTip.y,
                                skel.joints.entries.maxOf { (jid, v) ->
                                    if (jid == com.movecoach.rig.JointId.HEAD) v.y + skel.headRadius else v.y
                                }
                            )
                            assertEquals(
                                "$id ground pin mismatch",
                                groundY - 2.5f * fit.scale,
                                lowest,
                                1.0f
                            )
                        }
                    }

                    // Ensure auto-fitted figure strongly fills the comic stage panel
                    val fillW = (uMaxX - uMinX) / availW
                    val fillH = (uMaxY - uMinY) / availH
                    assertTrue(
                        "$id (H=$virtualH mirror=$mirrored) underfills stage: fillW=$fillW fillH=$fillH scale=${fit.scale}",
                        fillW >= 0.50f || fillH >= 0.68f
                    )
                }
            }
        }
    }

    @Test
    fun pixelHeadRendererDrawsDistinctFaceHairAndEyesAcrossAllFacings() {
        val requiredSlots = listOf(
            Palettes.SKIN_NEAR,
            Palettes.HAIR_HI,
            Palettes.HAIR_MID,
            Palettes.EYE_IRIS,
            Palettes.EYE_PUPIL,
            Palettes.EYE_GLINT
        )
        for (facing in Facing.values()) {
            for (tilt in listOf(0f, -18f, 18f)) {
                val canvas = SpriteCanvas(96, 96)
                PixelHeadRenderer.drawHead(canvas, 48f, 52f, 28f, facing, tilt)
                canvas.applyMorphologicalOutline()
                val slotSet = canvas.colorSlots.toSet()
                for (slot in requiredSlots) {
                    assertTrue("Missing slot $slot for facing=$facing tilt=$tilt", slot in slotSet)
                }
                assertTrue("Expected sel-out pixels for facing=$facing tilt=$tilt", canvas.countOutlinePixels() > 150)
            }
        }
    }

    @Test
    fun morphologicalOutlineProducesSelOutBorderPixels() {
        val choreo = MoveChoreographies.IDLE_BREATHE
        val sample = PoseEvaluator.sampleComic(choreo, 0f, false)
        val skel = PoseEvaluator.evaluate(sample.pose, 180f, 500f, scale = 8.5f)
        val (canvas, _, _) = RigRasterizer.buildCharacterSprite(skel, intScale = RigRasterizer.ART_PIXEL_SCALE, withOutline = true)
        assertTrue(
            "Expected high-res morphological exterior outline pixels (got ${canvas.countOutlinePixels()})",
            canvas.countOutlinePixels() > 350
        )
    }

    @Test
    fun steppedComicSamplingQuantizesAndEmitsGhostPoseAtPeak() {
        val squats = MoveChoreographies.get("air_squats")
        val sStart = PoseEvaluator.sampleComic(squats, 0.05f, false)
        val sHold = PoseEvaluator.sampleComic(squats, 0.25f, false)
        // Stepped hold: identical pose across majority of the beat
        assertEquals(sStart.pose, sHold.pose)

        // Peak hold emits ghost start pose so the comic afterimage reads clearly
        val sPeak = PoseEvaluator.sampleComic(squats, 0.50f, false)
        assertNotNull("Expected ghost pose at peak of air_squats", sPeak.ghostPose)
        assertTrue(sPeak.inPeakHold)
    }
}
