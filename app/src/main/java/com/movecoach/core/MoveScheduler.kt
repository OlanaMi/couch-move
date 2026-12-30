package com.movecoach.core

/**
 * Deterministic coverage-balancing move selector.
 *
 * Weights candidates inversely by daily [BodyZone] completion count, suppresses
 * back-to-back zones and recently skipped moves, and avoids repeating the last
 * two completed moves when alternatives exist.
 */
class MoveScheduler(seed: Int = 0x5A17E3B1) {
    private var rngState: Int = if (seed == 0) 0x5A17E3B1 else seed

    fun nextMove(
        config: CoachConfig,
        log: DailyCoverageLog,
        excludeIds: Set<String> = emptySet(),
        recentlySkippedIds: Set<String> = emptySet()
    ): MoveSpec {
        val filtered = filterCandidates(config)
        val nonExcluded = filtered.filter { it.id !in excludeIds }
        val pool = if (nonExcluded.isNotEmpty()) nonExcluded else filtered

        val recentTwo = log.recentMoveIds.take(2).toSet()
        val nonRecent = pool.filter { it.id !in recentTwo }
        val finalPool = if (nonRecent.isNotEmpty()) nonRecent else pool

        val lastZone = log.recentMoveIds.firstOrNull()?.let { MoveCatalog.byId(it)?.zone }

        val weights = DoubleArray(finalPool.size)
        var totalWeight = 0.0
        for (i in finalPool.indices) {
            val move = finalPool[i]
            val zoneCount = log.countFor(move.zone)
            var w = 1.0 / (1.0 + zoneCount * 2.5)
            if (move.zone == lastZone) {
                w *= 0.20
            }
            if (move.id in recentlySkippedIds) {
                w *= 0.15
            }
            weights[i] = w
            totalWeight += w
        }

        if (totalWeight <= 0.0) {
            return finalPool[nextInt(finalPool.size)]
        }

        var r = nextDouble() * totalWeight
        for (i in finalPool.indices) {
            r -= weights[i]
            if (r <= 0.0) {
                return finalPool[i]
            }
        }
        return finalPool.last()
    }

    private fun filterCandidates(config: CoachConfig): List<MoveSpec> {
        val strict = MoveCatalog.ALL.filter {
            config.postureFilter.allows(it.posture) && config.modalityFilter.allows(it.modality)
        }
        if (strict.isNotEmpty()) return strict

        val postureOnly = MoveCatalog.ALL.filter { config.postureFilter.allows(it.posture) }
        if (postureOnly.isNotEmpty()) return postureOnly

        return MoveCatalog.ALL
    }

    private fun nextInt(bound: Int): Int {
        val x = nextUInt32()
        return ((x.toLong() and 0xFFFF_FFFFL) % bound.toLong()).toInt()
    }

    private fun nextDouble(): Double {
        val x = nextUInt32().toLong() and 0xFFFF_FFFFL
        return x.toDouble() / 4294967296.0
    }

    private fun nextUInt32(): Int {
        var x = rngState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        rngState = x
        return x
    }
}
