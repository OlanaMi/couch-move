package com.movecoach.core

/**
 * Tracks daily completion counts per [BodyZone] and recent move history.
 * Resets automatically when [ensureDay] observes a new local YYYYMMDD [dayKey].
 */
data class DailyCoverageLog(
    val dayKey: Int = 0,
    val zoneCounts: Map<BodyZone, Int> = BodyZone.values().associateWith { 0 },
    val recentMoveIds: List<String> = emptyList()
) {
    val totalCompleted: Int
        get() = zoneCounts.values.sum()

    fun countFor(zone: BodyZone): Int = zoneCounts[zone] ?: 0

    fun ensureDay(currentDayKey: Int): DailyCoverageLog {
        return if (dayKey == currentDayKey) {
            this
        } else {
            DailyCoverageLog(dayKey = currentDayKey)
        }
    }

    fun recordCompletion(move: MoveSpec, currentDayKey: Int): DailyCoverageLog {
        val base = ensureDay(currentDayKey)
        val updatedCounts = base.zoneCounts.toMutableMap()
        updatedCounts[move.zone] = (updatedCounts[move.zone] ?: 0) + 1
        val updatedRecent = (listOf(move.id) + base.recentMoveIds.filter { it != move.id }).take(MAX_RECENT)
        return DailyCoverageLog(
            dayKey = currentDayKey,
            zoneCounts = updatedCounts,
            recentMoveIds = updatedRecent
        )
    }

    fun serialize(): String {
        val countsPart = BodyZone.values().joinToString(":") { (zoneCounts[it] ?: 0).toString() }
        val recentPart = recentMoveIds.take(MAX_RECENT).joinToString(":")
        return "$dayKey|$countsPart|$recentPart"
    }

    companion object {
        const val MAX_RECENT = 6

        fun parse(raw: String?): DailyCoverageLog {
            if (raw.isNullOrBlank()) return DailyCoverageLog()
            val parts = raw.split("|")
            if (parts.size < 2) return DailyCoverageLog()
            val dayKey = parts[0].toIntOrNull() ?: 0
            val countTokens = parts[1].split(":")
            val zones = BodyZone.values()
            val counts = mutableMapOf<BodyZone, Int>()
            for (i in zones.indices) {
                counts[zones[i]] = countTokens.getOrNull(i)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            }
            val recent = if (parts.size >= 3 && parts[2].isNotBlank()) {
                parts[2].split(":").filter { it.isNotBlank() }.take(MAX_RECENT)
            } else {
                emptyList()
            }
            return DailyCoverageLog(dayKey = dayKey, zoneCounts = counts, recentMoveIds = recent)
        }
    }
}
