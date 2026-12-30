package com.movecoach.core

enum class BodyZone(val code: String, val label: String) {
    NECK("NCK", "NECK"),
    SHOULDERS_CHEST("SHD", "SHOULDERS"),
    WRISTS_FOREARMS("WRS", "WRISTS"),
    THORACIC_SPINE("SPN", "SPINE"),
    HIPS_GLUTES("HIP", "HIPS"),
    LEGS_ANKLES("LEG", "LEGS"),
    EYES_BREATH("EYE", "RESET")
}

enum class PostureCategory(val label: String) {
    SEATED("SEATED"),
    STANDING("STAND"),
    FLOOR("FLOOR")
}

enum class MoveModality(val label: String) {
    MOBILITY("MOBILITY"),
    STRENGTH("STRENGTH"),
    RESET("RESET")
}

sealed class MovePacing {
    abstract val totalDurationSec: Int

    data class Reps(val count: Int, val secPerRep: Int) : MovePacing() {
        override val totalDurationSec: Int = count * secPerRep
    }

    data class Hold(val durationSec: Int) : MovePacing() {
        override val totalDurationSec: Int = durationSec
    }

    data class BilateralHold(val secPerSide: Int, val switchPauseSec: Int = 3) : MovePacing() {
        override val totalDurationSec: Int = secPerSide * 2 + switchPauseSec
    }

    data class BreathCycles(
        val cycles: Int,
        val inhaleSec: Int,
        val holdInSec: Int,
        val exhaleSec: Int,
        val holdOutSec: Int
    ) : MovePacing() {
        val cycleSec: Int = inhaleSec + holdInSec + exhaleSec + holdOutSec
        override val totalDurationSec: Int = cycles * cycleSec
    }
}

data class MoveSpec(
    val id: String,
    val name: String,
    val zone: BodyZone,
    val posture: PostureCategory,
    val modality: MoveModality,
    val pacing: MovePacing,
    val cue: String,
    val choreographyId: String = id
) {
    val totalDurationSec: Int get() = pacing.totalDurationSec
}

enum class ActiveWindow(val id: String, val label: String, val startMin: Int, val endMin: Int) {
    W_08_18("08-18", "08-18", 8 * 60, 18 * 60),
    W_09_18("09-18", "09-18", 9 * 60, 18 * 60),
    W_09_21("09-21", "09-21", 9 * 60, 21 * 60),
    ALL_DAY("all", "ALL DAY", 0, 24 * 60);

    fun isActive(minuteOfDay: Int): Boolean {
        val m = minuteOfDay.coerceIn(0, 24 * 60 - 1)
        return m in startMin until endMin
    }

    fun next(): ActiveWindow {
        val all = values()
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun byId(id: String): ActiveWindow = values().firstOrNull { it.id == id } ?: W_09_18
    }
}

enum class PostureFilter(val id: String, val label: String) {
    SEATED_ONLY("seated", "SEATED"),
    DESK_AND_STAND("stand", "NO FLOOR"),
    ALL_WITH_FLOOR("all", "ALL");

    fun allows(posture: PostureCategory): Boolean = when (this) {
        SEATED_ONLY -> posture == PostureCategory.SEATED
        DESK_AND_STAND -> posture != PostureCategory.FLOOR
        ALL_WITH_FLOOR -> true
    }

    fun next(): PostureFilter {
        val all = values()
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun byId(id: String): PostureFilter = values().firstOrNull { it.id == id } ?: ALL_WITH_FLOOR
    }
}

enum class ModalityFilter(val id: String, val label: String) {
    ALL("all", "ALL MIX"),
    MOBILITY_ONLY("mob", "MOBILITY"),
    STRENGTH_ONLY("str", "STRENGTH");

    fun allows(modality: MoveModality): Boolean = when (this) {
        ALL -> true
        MOBILITY_ONLY -> modality != MoveModality.STRENGTH
        STRENGTH_ONLY -> modality == MoveModality.STRENGTH
    }

    fun next(): ModalityFilter {
        val all = values()
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun byId(id: String): ModalityFilter = values().firstOrNull { it.id == id } ?: ALL
    }
}

enum class AudioCue {
    ALERT,
    START,
    SWITCH,
    COMPLETE
}

data class CoachConfig(
    val intervalMinutes: Int = 45,
    val activeWindow: ActiveWindow = ActiveWindow.W_09_18,
    val postureFilter: PostureFilter = PostureFilter.ALL_WITH_FLOOR,
    val modalityFilter: ModalityFilter = ModalityFilter.ALL,
    val chimeEnabled: Boolean = true,
    val proximityGestureEnabled: Boolean = true,
    val autoDimEnabled: Boolean = true,
    val paletteId: String = "day"
) {
    fun nextInterval(): CoachConfig {
        val idx = INTERVAL_OPTIONS.indexOf(intervalMinutes)
        val next = INTERVAL_OPTIONS[(idx + 1).coerceAtLeast(0) % INTERVAL_OPTIONS.size]
        return copy(intervalMinutes = next)
    }

    fun serialize(): String = listOf(
        intervalMinutes.toString(),
        activeWindow.id,
        postureFilter.id,
        modalityFilter.id,
        if (chimeEnabled) "1" else "0",
        if (proximityGestureEnabled) "1" else "0",
        if (autoDimEnabled) "1" else "0",
        paletteId
    ).joinToString(",")

    companion object {
        val INTERVAL_OPTIONS = listOf(20, 30, 45, 60, 90)

        fun parse(raw: String?): CoachConfig {
            if (raw.isNullOrBlank()) return CoachConfig()
            val parts = raw.split(",")
            if (parts.size < 8) return CoachConfig()
            val interval = parts[0].toIntOrNull()?.takeIf { it in INTERVAL_OPTIONS } ?: 45
            return CoachConfig(
                intervalMinutes = interval,
                activeWindow = ActiveWindow.byId(parts[1]),
                postureFilter = PostureFilter.byId(parts[2]),
                modalityFilter = ModalityFilter.byId(parts[3]),
                chimeEnabled = parts[4] != "0",
                proximityGestureEnabled = parts[5] != "0",
                autoDimEnabled = parts[6] != "0",
                paletteId = parts[7].ifBlank { "day" }
            )
        }
    }
}
