package com.movecoach

import com.movecoach.core.MoveCatalog
import com.movecoach.render.BitmapFonts
import com.movecoach.render.CoachRenderer
import com.movecoach.render.HeadSprites
import com.movecoach.render.RigRasterizer
import com.movecoach.rig.Facing
import com.movecoach.rig.JointId
import com.movecoach.rig.MoveChoreographies
import com.movecoach.rig.PoseEvaluator
import com.movecoach.rig.Skeleton2D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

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

                    // Ensure auto-fitted figure fills the comic stage panel cleanly
                    val fillW = (uMaxX - uMinX) / availW
                    val fillH = (uMaxY - uMinY) / availH
                    assertTrue(
                        "$id (H=$virtualH mirror=$mirrored) underfills stage: fillW=$fillW fillH=$fillH scale=${fit.scale}",
                        fillW >= 0.45f || fillH >= 0.62f
                    )
                }
            }
        }
    }

    @Test
    fun headSpritesAreValid28x28AsciiGridsWithValidLegend() {
        val allSprites = mapOf(
            "FRONT" to HeadSprites.FRONT,
            "SIDE_RIGHT" to HeadSprites.SIDE_RIGHT,
            "THREE_QUARTER" to HeadSprites.THREE_QUARTER
        )
        for ((name, rows) in allSprites) {
            assertEquals("$name height", 28, rows.size)
            for (r in rows.indices) {
                assertEquals("$name row $r width", 28, rows[r].length)
                for (c in rows[r].indices) {
                    val ch = rows[r][c]
                    assertTrue(
                        "$name unknown char '$ch' at ($c, $r)",
                        HeadSprites.LEGEND.containsKey(ch)
                    )
                }
            }
        }
    }

    @Test
    fun morphologicalOutlineProducesSelOutBorderPixels() {
        val choreo = MoveChoreographies.IDLE_BREATHE
        val sample = PoseEvaluator.sampleComic(choreo, 0f, false)
        val skel = PoseEvaluator.evaluate(sample.pose, 180f, 500f, scale = 4f)
        val (canvas, _, _) = RigRasterizer.buildCharacterSprite(skel, intScale = 4, withOutline = true)
        assertTrue(
            "Expected morphological exterior outline pixels (got ${canvas.countOutlinePixels()})",
            canvas.countOutlinePixels() > 160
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

    @Test
    fun floorMovesAndStandingQuadMaintainPhysicalContact() {
        fun evalAt(id: String, t: Float) =
            PoseEvaluator.evaluate(PoseEvaluator.sample(MoveChoreographies.get(id), t, false).first, 0f, 0f, scale = 1f)

        for (t in listOf(0f, 0.5f)) {
            val plank = evalAt("plank_hold", t)
            val plankDiff = abs(plank.joint(JointId.R_ELBOW).y - plank.joint(JointId.R_ANKLE).y)
            assertTrue("plank_hold (t=$t) elbow/ankle y mismatch: $plankDiff", plankDiff <= 2.0f)

            val catCow = evalAt("cat_cow", t)
            val ccDiff = abs(catCow.joint(JointId.R_WRIST).y - catCow.joint(JointId.R_KNEE).y)
            assertTrue("cat_cow (t=$t) wrist/knee y mismatch: $ccDiff", ccDiff <= 2.5f)

            val child = evalAt("childs_pose", t)
            assertTrue("childs_pose (t=$t) knee should be ahead of ankle", child.joint(JointId.R_KNEE).x > child.joint(JointId.R_ANKLE).x)
            val cpDiff = abs(child.joint(JointId.R_WRIST).y - child.joint(JointId.R_KNEE).y)
            assertTrue("childs_pose (t=$t) wrist/knee y mismatch: $cpDiff", cpDiff <= 3.0f)

            val quad = evalAt("standing_quad", t)
            val rw = quad.joint(JointId.R_WRIST)
            val ra = quad.joint(JointId.R_ANKLE)
            val dist = hypot(rw.x - ra.x, rw.y - ra.y)
            assertTrue("standing_quad (t=$t) R_WRIST to R_ANKLE dist=$dist", dist <= 3.0f)
        }

        val bridgePeak = evalAt("glute_bridge", 0.5f)
        assertTrue(
            "glute_bridge peak pelvis (${bridgePeak.joint(JointId.PELVIS).y}) should be above chest (${bridgePeak.joint(JointId.CHEST).y})",
            bridgePeak.joint(JointId.PELVIS).y < bridgePeak.joint(JointId.CHEST).y
        )
        val bridgeDiff = abs((bridgePeak.joint(JointId.R_ANKLE).y + 3.0f) - (bridgePeak.joint(JointId.HEAD).y + Skeleton2D.HEAD_RADIUS))
        assertTrue("glute_bridge peak foot/head ground mismatch: $bridgeDiff", bridgeDiff <= 3.0f)
    }

    @Test
    fun sideProfileKneesNeverBendBackward() {
        val allIds = MoveCatalog.ALL.map { it.choreographyId } + listOf("idle_breathe", "celebrate")
        for (id in allIds) {
            val choreo = MoveChoreographies.get(id)
            for (kf in choreo.keyframes) {
                val p = kf.pose
                when (p.facing) {
                    Facing.SIDE_RIGHT -> {
                        assertTrue(
                            "$id (t=${kf.t}) SIDE_RIGHT left knee bent backward: lThigh=${p.lThigh} < lShin=${p.lShin}",
                            p.lThigh >= p.lShin
                        )
                        assertTrue(
                            "$id (t=${kf.t}) SIDE_RIGHT right knee bent backward: rThigh=${p.rThigh} < rShin=${p.rShin}",
                            p.rThigh >= p.rShin
                        )
                    }
                    Facing.SIDE_LEFT -> {
                        assertTrue(
                            "$id (t=${kf.t}) SIDE_LEFT left knee bent backward: lThigh=${p.lThigh} > lShin=${p.lShin}",
                            p.lThigh <= p.lShin
                        )
                        assertTrue(
                            "$id (t=${kf.t}) SIDE_LEFT right knee bent backward: rThigh=${p.rThigh} > rShin=${p.rShin}",
                            p.rThigh <= p.rShin
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}
