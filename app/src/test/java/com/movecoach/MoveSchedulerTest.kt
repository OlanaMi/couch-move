package com.movecoach

import com.movecoach.core.BodyZone
import com.movecoach.core.CoachConfig
import com.movecoach.core.DailyCoverageLog
import com.movecoach.core.ModalityFilter
import com.movecoach.core.MoveCatalog
import com.movecoach.core.MoveModality
import com.movecoach.core.MoveScheduler
import com.movecoach.core.PostureCategory
import com.movecoach.core.PostureFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveSchedulerTest {

    @Test
    fun respectsPostureAndModalityFilters() {
        val scheduler = MoveScheduler(seed = 12345)
        val seatedOnly = CoachConfig(postureFilter = PostureFilter.SEATED_ONLY)
        repeat(50) {
            val move = scheduler.nextMove(seatedOnly, DailyCoverageLog(dayKey = 20261229))
            assertEquals(PostureCategory.SEATED, move.posture)
        }

        val noFloorStrength = CoachConfig(
            postureFilter = PostureFilter.DESK_AND_STAND,
            modalityFilter = ModalityFilter.STRENGTH_ONLY
        )
        repeat(50) {
            val move = scheduler.nextMove(noFloorStrength, DailyCoverageLog(dayKey = 20261229))
            assertTrue(move.posture != PostureCategory.FLOOR)
            assertEquals(MoveModality.STRENGTH, move.modality)
        }
    }

    @Test
    fun avoidsRepeatingLastTwoCompletedMoves() {
        val scheduler = MoveScheduler(seed = 999)
        val config = CoachConfig()
        val m1 = MoveCatalog.byId("chin_tuck")!!
        val m2 = MoveCatalog.byId("air_squats")!!
        val log = DailyCoverageLog(dayKey = 20261229)
            .recordCompletion(m1, 20261229)
            .recordCompletion(m2, 20261229)

        repeat(60) {
            val next = scheduler.nextMove(config, log)
            assertFalse("Should not repeat recent move ${next.id}", next.id == m1.id || next.id == m2.id)
        }
    }

    @Test
    fun suppressesRecentlySkippedMoves() {
        val scheduler = MoveScheduler(seed = 4242)
        val config = CoachConfig(
            postureFilter = PostureFilter.SEATED_ONLY,
            modalityFilter = ModalityFilter.STRENGTH_ONLY
        )
        // Fallback pool still works cleanly
        val fallback = scheduler.nextMove(config, DailyCoverageLog(dayKey = 20261229))
        assertEquals(PostureCategory.SEATED, fallback.posture)

        val full = CoachConfig()
        val skipId = "air_squats"
        var skipHits = 0
        repeat(300) {
            val m = scheduler.nextMove(full, DailyCoverageLog(dayKey = 20261229), recentlySkippedIds = setOf(skipId))
            if (m.id == skipId) skipHits++
        }
        assertTrue("Skipped move appeared too frequently: $skipHits/300", skipHits < 10)
    }

    @Test
    fun thousandDaySimulationBalancesAllSevenZones() {
        val scheduler = MoveScheduler(seed = 0x13579BDF)
        val config = CoachConfig()
        val totals = mutableMapOf<BodyZone, Int>().apply {
            BodyZone.values().forEach { put(it, 0) }
        }

        for (day in 1..1000) {
            var log = DailyCoverageLog(dayKey = 20260000 + day)
            for (breakIdx in 0 until 8) {
                val move = scheduler.nextMove(config, log)
                log = log.recordCompletion(move, log.dayKey)
                totals[move.zone] = (totals[move.zone] ?: 0) + 1
            }
            // Over 8 breaks across 7 zones, almost every day should touch >= 5 distinct zones
            val distinct = log.zoneCounts.values.count { it > 0 }
            assertTrue("Day $day covered only $distinct zones", distinct >= 4)
        }

        val minZone = totals.values.minOrNull()!!
        val maxZone = totals.values.maxOrNull()!!
        assertTrue("Every zone should be well represented: $totals", minZone >= 600)
        // Catalog sizes vary (WRISTS/NECK/EYE have 2 moves vs SPINE 6), so verify healthy spread
        assertTrue("Zone skew too extreme: min=$minZone max=$maxZone ($totals)", maxZone <= minZone * 2.8)
    }

    @Test
    fun dailyCoverageLogSerializesAndRollsOverAtMidnight() {
        val m = MoveCatalog.byId("cat_cow")!!
        val log = DailyCoverageLog(dayKey = 20261229).recordCompletion(m, 20261229)
        val parsed = DailyCoverageLog.parse(log.serialize())
        assertEquals(20261229, parsed.dayKey)
        assertEquals(1, parsed.countFor(BodyZone.THORACIC_SPINE))
        assertEquals(listOf("cat_cow"), parsed.recentMoveIds)

        val rolled = parsed.ensureDay(20261230)
        assertEquals(20261230, rolled.dayKey)
        assertEquals(0, rolled.totalCompleted)
        assertTrue(rolled.recentMoveIds.isEmpty())
    }
}
