package com.movecoach.core

import kotlin.math.floor

enum class SessionPhase {
    IDLE,
    ALERT,
    ACTIVE,
    COMPLETE
}

enum class SubPhase {
    NONE,
    LEFT,
    SWITCH,
    RIGHT,
    REP,
    HOLD,
    INHALE,
    HOLD_IN,
    EXHALE,
    HOLD_OUT
}

data class ActiveProgress(
    val elapsedSec: Float,
    val totalSec: Float,
    val fraction: Float,
    val remainingSec: Int,
    val subPhase: SubPhase,
    val subPhaseLabel: String,
    val subPhaseRemainingSec: Int,
    val repIndex: Int,
    val repTotal: Int,
    val cycleProgress: Float,
    val mirroredRight: Boolean
)

data class SessionSnapshot(
    val phase: SessionPhase,
    val currentMove: MoveSpec?,
    val nextDueInSec: Int,
    val isQuietHours: Boolean,
    val quietUntilMinuteOfDay: Int,
    val paused: Boolean,
    val activeProgress: ActiveProgress?,
    val log: DailyCoverageLog,
    val completedZone: BodyZone?,
    val completeBannerSecLeft: Float,
    val overdue: Boolean
)

/**
 * Pure-Kotlin state machine driving `IDLE -> ALERT -> ACTIVE -> COMPLETE -> IDLE`.
 *
 * All time progression is explicit via [tick] so the entire lifecycle is
 * deterministically unit-testable with zero Android framework dependencies.
 */
class SessionStateMachine(
    private val scheduler: MoveScheduler = MoveScheduler(),
    initialConfig: CoachConfig = CoachConfig(),
    initialLog: DailyCoverageLog = DailyCoverageLog()
) {
    var config: CoachConfig = initialConfig
        private set

    var log: DailyCoverageLog = initialLog
        private set

    var phase: SessionPhase = SessionPhase.IDLE
        private set

    var currentMove: MoveSpec? = null
        private set

    var paused: Boolean = false
        private set

    var onAudioCue: ((AudioCue) -> Unit)? = null
    var onLogChanged: ((DailyCoverageLog) -> Unit)? = null

    private var dueEpochMs: Long = -1L
    private var lastWallEpochMs: Long = 0L
    private var lastDayKey: Int = 0
    private var lastMinuteOfDay: Int = 0

    private var alertElapsedSec: Float = 0f
    private var alertRechimed: Boolean = false
    private var activeElapsedSec: Float = 0f
    private var completeElapsedSec: Float = 0f
    private var lastSubPhase: SubPhase = SubPhase.NONE
    private var completedZone: BodyZone? = null
    private val sessionSkippedIds = mutableSetOf<String>()

    fun updateConfig(newConfig: CoachConfig, nowEpochMs: Long, minuteOfDay: Int) {
        val intervalChanged = newConfig.intervalMinutes != config.intervalMinutes
        config = newConfig
        if (phase == SessionPhase.IDLE && (intervalChanged || dueEpochMs < 0L)) {
            scheduleNextDue(nowEpochMs, minuteOfDay)
        }
    }

    fun syncDay(dayKey: Int) {
        val rolled = log.ensureDay(dayKey)
        if (rolled !== log) {
            log = rolled
            sessionSkippedIds.clear()
            onLogChanged?.invoke(log)
        }
        lastDayKey = dayKey
    }

    fun tick(dtSec: Float, nowEpochMs: Long, dayKey: Int, minuteOfDay: Int) {
        val safeDt = dtSec.coerceIn(0f, MAX_DT_SEC)
        lastWallEpochMs = nowEpochMs
        lastMinuteOfDay = minuteOfDay
        syncDay(dayKey)

        if (dueEpochMs < 0L) {
            scheduleNextDue(nowEpochMs, minuteOfDay)
        }

        when (phase) {
            SessionPhase.IDLE -> {
                if (config.activeWindow.isActive(minuteOfDay) && nowEpochMs >= dueEpochMs) {
                    enterAlert()
                }
            }

            SessionPhase.ALERT -> {
                alertElapsedSec += safeDt
                if (!alertRechimed && alertElapsedSec >= ALERT_RECHIME_SEC) {
                    alertRechimed = true
                    onAudioCue?.invoke(AudioCue.ALERT)
                }
            }

            SessionPhase.ACTIVE -> {
                if (!paused) {
                    val move = currentMove ?: return
                    activeElapsedSec += safeDt
                    val progress = computeProgress(move, activeElapsedSec)
                    if (lastSubPhase != SubPhase.SWITCH && progress.subPhase == SubPhase.SWITCH) {
                        onAudioCue?.invoke(AudioCue.SWITCH)
                    }
                    lastSubPhase = progress.subPhase
                    if (activeElapsedSec >= move.totalDurationSec.toFloat()) {
                        completeCurrent(nowEpochMs, dayKey, minuteOfDay)
                    }
                }
            }

            SessionPhase.COMPLETE -> {
                completeElapsedSec += safeDt
                if (completeElapsedSec >= COMPLETE_DISPLAY_SEC) {
                    phase = SessionPhase.IDLE
                    currentMove = null
                    completedZone = null
                    scheduleNextDue(nowEpochMs, minuteOfDay)
                }
            }
        }
    }

    fun moveNow(nowEpochMs: Long, dayKey: Int, minuteOfDay: Int) {
        syncDay(dayKey)
        lastWallEpochMs = nowEpochMs
        lastMinuteOfDay = minuteOfDay
        val move = scheduler.nextMove(config, log, recentlySkippedIds = sessionSkippedIds)
        enterActive(move)
    }

    fun triggerAlertPreview(nowEpochMs: Long, dayKey: Int, minuteOfDay: Int) {
        syncDay(dayKey)
        lastWallEpochMs = nowEpochMs
        lastMinuteOfDay = minuteOfDay
        enterAlert()
    }

    fun start(): Boolean {
        if (phase != SessionPhase.ALERT) return false
        val move = currentMove ?: scheduler.nextMove(config, log, recentlySkippedIds = sessionSkippedIds)
        enterActive(move)
        return true
    }

    fun swap(): Boolean {
        if (phase != SessionPhase.ALERT && phase != SessionPhase.ACTIVE) return false
        val curId = currentMove?.id
        val excludes = if (curId != null) setOf(curId) else emptySet()
        val next = scheduler.nextMove(config, log, excludeIds = excludes, recentlySkippedIds = sessionSkippedIds)
        currentMove = next
        if (phase == SessionPhase.ACTIVE) {
            activeElapsedSec = 0f
            paused = false
            lastSubPhase = computeProgress(next, 0f).subPhase
        } else {
            alertElapsedSec = 0f
        }
        return true
    }

    fun snooze(minutes: Int = 10, nowEpochMs: Long = lastWallEpochMs): Boolean {
        if (phase != SessionPhase.ALERT) return false
        currentMove?.id?.let { sessionSkippedIds.add(it) }
        phase = SessionPhase.IDLE
        currentMove = null
        alertElapsedSec = 0f
        alertRechimed = false
        dueEpochMs = nowEpochMs + minutes * 60_000L
        return true
    }

    fun skip(nowEpochMs: Long = lastWallEpochMs, minuteOfDay: Int = lastMinuteOfDay): Boolean {
        if (phase != SessionPhase.ALERT && phase != SessionPhase.ACTIVE) return false
        currentMove?.id?.let { sessionSkippedIds.add(it) }
        phase = SessionPhase.IDLE
        currentMove = null
        paused = false
        alertElapsedSec = 0f
        alertRechimed = false
        scheduleNextDue(nowEpochMs, minuteOfDay)
        return true
    }

    fun togglePause(): Boolean {
        if (phase != SessionPhase.ACTIVE) return false
        paused = !paused
        return true
    }

    fun done(nowEpochMs: Long = lastWallEpochMs, dayKey: Int = lastDayKey, minuteOfDay: Int = lastMinuteOfDay): Boolean {
        return when (phase) {
            SessionPhase.ACTIVE -> {
                completeCurrent(nowEpochMs, dayKey, minuteOfDay)
                true
            }
            SessionPhase.COMPLETE -> {
                phase = SessionPhase.IDLE
                currentMove = null
                completedZone = null
                scheduleNextDue(nowEpochMs, minuteOfDay)
                true
            }
            else -> false
        }
    }

    /**
     * Handles a proximity-sensor wave gesture.
     * Ignored in [SessionPhase.IDLE] to prevent accidental desk-reach triggers.
     */
    fun onProximityWave(
        nowEpochMs: Long = lastWallEpochMs,
        dayKey: Int = lastDayKey,
        minuteOfDay: Int = lastMinuteOfDay
    ): Boolean {
        if (!config.proximityGestureEnabled) return false
        return when (phase) {
            SessionPhase.IDLE -> false
            SessionPhase.ALERT -> start()
            SessionPhase.ACTIVE -> if (activeElapsedSec >= MIN_WAVE_COMPLETE_SEC) {
                completeCurrent(nowEpochMs, dayKey, minuteOfDay)
                true
            } else {
                false
            }
            SessionPhase.COMPLETE -> done(nowEpochMs, dayKey, minuteOfDay)
        }
    }

    fun snapshot(nowEpochMs: Long = lastWallEpochMs, minuteOfDay: Int = lastMinuteOfDay): SessionSnapshot {
        val move = currentMove
        val isQuiet = !config.activeWindow.isActive(minuteOfDay)
        val remainingDueSec = if (dueEpochMs < 0L) {
            config.intervalMinutes * 60
        } else {
            ((dueEpochMs - nowEpochMs) / 1000L).toInt().coerceAtLeast(0)
        }
        val activeProgress = if (phase == SessionPhase.ACTIVE && move != null) {
            computeProgress(move, activeElapsedSec)
        } else {
            null
        }
        return SessionSnapshot(
            phase = phase,
            currentMove = move,
            nextDueInSec = remainingDueSec,
            isQuietHours = isQuiet,
            quietUntilMinuteOfDay = config.activeWindow.startMin,
            paused = paused,
            activeProgress = activeProgress,
            log = log,
            completedZone = completedZone,
            completeBannerSecLeft = (COMPLETE_DISPLAY_SEC - completeElapsedSec).coerceAtLeast(0f),
            overdue = phase == SessionPhase.ALERT && alertElapsedSec >= ALERT_RECHIME_SEC
        )
    }

    private fun enterAlert() {
        currentMove = scheduler.nextMove(config, log, recentlySkippedIds = sessionSkippedIds)
        phase = SessionPhase.ALERT
        paused = false
        alertElapsedSec = 0f
        alertRechimed = false
        onAudioCue?.invoke(AudioCue.ALERT)
    }

    private fun enterActive(move: MoveSpec) {
        currentMove = move
        phase = SessionPhase.ACTIVE
        paused = false
        activeElapsedSec = 0f
        lastSubPhase = computeProgress(move, 0f).subPhase
        onAudioCue?.invoke(AudioCue.START)
    }

    private fun completeCurrent(nowEpochMs: Long, dayKey: Int, minuteOfDay: Int) {
        val move = currentMove
        if (move != null) {
            completedZone = move.zone
            sessionSkippedIds.remove(move.id)
            log = log.recordCompletion(move, dayKey)
            onLogChanged?.invoke(log)
        }
        phase = SessionPhase.COMPLETE
        paused = false
        completeElapsedSec = 0f
        currentMove = move
        scheduleNextDue(nowEpochMs, minuteOfDay)
        onAudioCue?.invoke(AudioCue.COMPLETE)
    }

    private fun scheduleNextDue(nowEpochMs: Long, minuteOfDay: Int) {
        dueEpochMs = nowEpochMs + config.intervalMinutes * 60_000L
        lastWallEpochMs = nowEpochMs
        lastMinuteOfDay = minuteOfDay
    }

    companion object {
        const val ALERT_RECHIME_SEC = 300f
        const val COMPLETE_DISPLAY_SEC = 3.5f
        const val MIN_WAVE_COMPLETE_SEC = 3.0f
        private const val MAX_DT_SEC = 0.5f

        fun computeProgress(move: MoveSpec, elapsedSec: Float): ActiveProgress {
            val total = move.totalDurationSec.toFloat().coerceAtLeast(1f)
            val e = elapsedSec.coerceIn(0f, total)
            val remaining = (total - e).toInt().coerceAtLeast(0)
            val fraction = (e / total).coerceIn(0f, 1f)

            return when (val p = move.pacing) {
                is MovePacing.Reps -> {
                    val repDur = p.secPerRep.toFloat().coerceAtLeast(1f)
                    val repIdx = floor(e / repDur).toInt().coerceIn(0, p.count - 1) + 1
                    val inRep = ((e % repDur) / repDur).coerceIn(0f, 1f)
                    val subLeft = (repDur - (e % repDur)).toInt().coerceAtLeast(0)
                    ActiveProgress(
                        elapsedSec = e,
                        totalSec = total,
                        fraction = fraction,
                        remainingSec = remaining,
                        subPhase = SubPhase.REP,
                        subPhaseLabel = "REP $repIdx/${p.count}",
                        subPhaseRemainingSec = subLeft,
                        repIndex = repIdx,
                        repTotal = p.count,
                        cycleProgress = inRep,
                        mirroredRight = (move.id == "reverse_lunges" && repIdx % 2 == 0)
                    )
                }

                is MovePacing.Hold -> {
                    val cycle = 4f
                    val cp = ((e % cycle) / cycle).coerceIn(0f, 1f)
                    ActiveProgress(
                        elapsedSec = e,
                        totalSec = total,
                        fraction = fraction,
                        remainingSec = remaining,
                        subPhase = SubPhase.HOLD,
                        subPhaseLabel = "HOLD ${remaining}S",
                        subPhaseRemainingSec = remaining,
                        repIndex = 1,
                        repTotal = 1,
                        cycleProgress = cp,
                        mirroredRight = false
                    )
                }

                is MovePacing.BilateralHold -> {
                    val sideSec = p.secPerSide.toFloat().coerceAtLeast(1f)
                    val pauseSec = p.switchPauseSec.toFloat().coerceAtLeast(0f)
                    when {
                        e < sideSec -> {
                            val left = (sideSec - e).toInt().coerceAtLeast(0)
                            val cp = ((e % 4f) / 4f).coerceIn(0f, 1f)
                            ActiveProgress(
                                e, total, fraction, remaining,
                                SubPhase.LEFT, "LEFT ${left}S", left, 1, 2, cp, false
                            )
                        }
                        e < sideSec + pauseSec -> {
                            val left = (sideSec + pauseSec - e).toInt().coerceAtLeast(0)
                            ActiveProgress(
                                e, total, fraction, remaining,
                                SubPhase.SWITCH, "SWITCH ${left}S", left, 1, 2, 0f, true
                            )
                        }
                        else -> {
                            val rightElapsed = (e - sideSec - pauseSec).coerceIn(0f, sideSec)
                            val left = (sideSec - rightElapsed).toInt().coerceAtLeast(0)
                            val cp = ((rightElapsed % 4f) / 4f).coerceIn(0f, 1f)
                            ActiveProgress(
                                e, total, fraction, remaining,
                                SubPhase.RIGHT, "RIGHT ${left}S", left, 2, 2, cp, true
                            )
                        }
                    }
                }

                is MovePacing.BreathCycles -> {
                    val cycleSec = p.cycleSec.toFloat().coerceAtLeast(1f)
                    val cycleIdx = floor(e / cycleSec).toInt().coerceIn(0, p.cycles - 1) + 1
                    val inCycle = e % cycleSec
                    val cp = (inCycle / cycleSec).coerceIn(0f, 1f)
                    val (sub, label, left) = when {
                        inCycle < p.inhaleSec -> {
                            val rem = (p.inhaleSec - inCycle).toInt().coerceAtLeast(1)
                            Triple(SubPhase.INHALE, "INHALE ${rem}S", rem)
                        }
                        inCycle < p.inhaleSec + p.holdInSec -> {
                            val rem = (p.inhaleSec + p.holdInSec - inCycle).toInt().coerceAtLeast(1)
                            Triple(SubPhase.HOLD_IN, "HOLD ${rem}S", rem)
                        }
                        inCycle < p.inhaleSec + p.holdInSec + p.exhaleSec -> {
                            val rem = (p.inhaleSec + p.holdInSec + p.exhaleSec - inCycle).toInt().coerceAtLeast(1)
                            Triple(SubPhase.EXHALE, "EXHALE ${rem}S", rem)
                        }
                        else -> {
                            val rem = (cycleSec - inCycle).toInt().coerceAtLeast(1)
                            Triple(SubPhase.HOLD_OUT, "HOLD ${rem}S", rem)
                        }
                    }
                    ActiveProgress(
                        e, total, fraction, remaining,
                        sub, "$label · $cycleIdx/${p.cycles}", left, cycleIdx, p.cycles, cp, false
                    )
                }
            }
        }
    }
}
