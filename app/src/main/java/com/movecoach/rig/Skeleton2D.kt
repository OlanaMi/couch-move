package com.movecoach.rig

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class Facing {
    FRONT,
    SIDE_RIGHT,
    SIDE_LEFT,
    THREE_QUARTER
}

enum class StageProp {
    NONE,
    CHAIR,
    DESK,
    WALL,
    FLOOR_MAT,
    EYE_TARGET,
    BREATH_BOX
}

enum class CueArrow {
    NONE,
    UP,
    DOWN,
    LEFT,
    RIGHT,
    ROTATE_CW,
    ROTATE_CCW,
    EXPAND,
    CONTRACT
}

enum class JointId {
    PELVIS,
    LUMBAR,
    CHEST,
    NECK,
    HEAD,
    L_SHOULDER,
    L_ELBOW,
    L_WRIST,
    R_SHOULDER,
    R_ELBOW,
    R_WRIST,
    L_HIP,
    L_KNEE,
    L_ANKLE,
    R_HIP,
    R_KNEE,
    R_ANKLE
}

enum class Easing {
    LINEAR,
    EASE_IN_OUT_SINE,
    EASE_IN_OUT_CUBIC
}

data class Vec2(val x: Float, val y: Float)

/**
 * World-space FK pose.
 *
 * Angle convention (degrees): `0 = straight down (+y)`, `+90 = right (+x)`,
 * `-90 = left (-x)`, `180 / -180 = straight up (-y)`.
 * Therefore neutral upright torso/neck/head segments sit at `180`,
 * and tilting right/forward (facing right) subtracts from `180` (e.g. `145`).
 * Mirroring across X simply negates every angle and [pelvisDx], swaps L/R limbs,
 * and flips `SIDE_RIGHT <-> SIDE_LEFT`.
 */
data class Pose(
    val spine: Float = 180f,
    val chest: Float = 180f,
    val head: Float = 180f,
    val lUpperArm: Float = -12f,
    val lForearm: Float = -6f,
    val rUpperArm: Float = 12f,
    val rForearm: Float = 6f,
    val lThigh: Float = -6f,
    val lShin: Float = -2f,
    val rThigh: Float = 6f,
    val rShin: Float = 2f,
    val pelvisDx: Float = 0f,
    val pelvisDy: Float = 0f,
    val facing: Facing = Facing.FRONT,
    val autoGroundPin: Boolean = true
) {
    fun mirrorX(): Pose = Pose(
        spine = -spine,
        chest = -chest,
        head = -head,
        lUpperArm = -rUpperArm,
        lForearm = -rForearm,
        rUpperArm = -lUpperArm,
        rForearm = -lForearm,
        lThigh = -rThigh,
        lShin = -rShin,
        rThigh = -lThigh,
        rShin = -lShin,
        pelvisDx = -pelvisDx,
        pelvisDy = pelvisDy,
        facing = when (facing) {
            Facing.SIDE_RIGHT -> Facing.SIDE_LEFT
            Facing.SIDE_LEFT -> Facing.SIDE_RIGHT
            else -> facing
        },
        autoGroundPin = autoGroundPin
    )
}

data class Keyframe(
    val t: Float,
    val pose: Pose,
    val cueArrow: CueArrow = CueArrow.NONE,
    val easing: Easing = Easing.EASE_IN_OUT_SINE
)

data class MoveChoreography(
    val id: String,
    val prop: StageProp,
    val focusJoint: JointId,
    val keyframes: List<Keyframe>,
    val cycleSec: Float = 4f,
    val mirroredForRightSide: Boolean = true,
    val propOffsetX: Float = 0f
)

data class EvaluatedSkeleton(
    val joints: Map<JointId, Vec2>,
    val lFootTip: Vec2,
    val rFootTip: Vec2,
    val facing: Facing,
    val cueArrow: CueArrow,
    val headRadius: Float,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float
) {
    fun joint(id: JointId): Vec2 = joints.getValue(id)
}

object Skeleton2D {
    const val LEN_LUMBAR = 10f
    const val LEN_CHEST = 12f
    const val LEN_NECK = 4f
    const val LEN_HEAD_OFFSET = 8f
    const val HEAD_RADIUS = 5.5f

    const val LEN_UPPER_ARM = 12f
    const val LEN_FOREARM = 11f
    const val LEN_THIGH = 16f
    const val LEN_SHIN = 15f
    const val LEN_FOOT = 5f

    const val SHOULDER_HALF_W_FRONT = 7f
    const val SHOULDER_HALF_W_THREE_Q = 5f
    const val SHOULDER_HALF_W_SIDE = 1f

    const val HIP_HALF_W_FRONT = 4f
    const val HIP_HALF_W_THREE_Q = 2.5f
    const val HIP_HALF_W_SIDE = 0f

    const val LIMB_PAD = 3.5f
}

object PoseEvaluator {

    fun sample(
        choreography: MoveChoreography,
        cycleProgress: Float,
        mirroredRight: Boolean = false
    ): Pair<Pose, CueArrow> {
        val frames = choreography.keyframes
        require(frames.isNotEmpty()) { "Choreography '${choreography.id}' has no keyframes" }
        val u = cycleProgress.coerceIn(0f, 1f)

        var prev = frames.first()
        var next = frames.last()
        for (i in 0 until frames.lastIndex) {
            val a = frames[i]
            val b = frames[i + 1]
            if (u >= a.t && u <= b.t) {
                prev = a
                next = b
                break
            }
        }

        val span = (next.t - prev.t)
        val rawT = if (span <= 1e-5f) 0f else ((u - prev.t) / span).coerceIn(0f, 1f)
        val easedT = applyEasing(rawT, prev.easing)

        val pose = lerpPose(prev.pose, next.pose, easedT)
        val rawArrow = if (rawT < 0.85f) prev.cueArrow else next.cueArrow

        return if (mirroredRight && choreography.mirroredForRightSide) {
            pose.mirrorX() to mirrorArrow(rawArrow)
        } else {
            pose to rawArrow
        }
    }

    fun evaluate(
        pose: Pose,
        centerX: Float,
        groundY: Float,
        cueArrow: CueArrow = CueArrow.NONE,
        scale: Float = 1f
    ): EvaluatedSkeleton {
        val s = scale
        val pelvis0 = Vec2(centerX + pose.pelvisDx * s, groundY - 32f * s + pose.pelvisDy * s)
        val lumbar = step(pelvis0, pose.spine, Skeleton2D.LEN_LUMBAR * s)
        val chest = step(lumbar, pose.chest, Skeleton2D.LEN_CHEST * s)
        val neck = step(chest, pose.chest, Skeleton2D.LEN_NECK * s)
        val head = step(neck, pose.head, Skeleton2D.LEN_HEAD_OFFSET * s)

        val shoulderHalf = when (pose.facing) {
            Facing.FRONT -> Skeleton2D.SHOULDER_HALF_W_FRONT
            Facing.THREE_QUARTER -> Skeleton2D.SHOULDER_HALF_W_THREE_Q
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> Skeleton2D.SHOULDER_HALF_W_SIDE
        } * s
        val hipHalf = when (pose.facing) {
            Facing.FRONT -> Skeleton2D.HIP_HALF_W_FRONT
            Facing.THREE_QUARTER -> Skeleton2D.HIP_HALF_W_THREE_Q
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> Skeleton2D.HIP_HALF_W_SIDE
        } * s

        val lShoulder = Vec2(chest.x - shoulderHalf, chest.y + 1f * s)
        val rShoulder = Vec2(chest.x + shoulderHalf, chest.y + 1f * s)
        val lElbow = step(lShoulder, pose.lUpperArm, Skeleton2D.LEN_UPPER_ARM * s)
        val lWrist = step(lElbow, pose.lForearm, Skeleton2D.LEN_FOREARM * s)
        val rElbow = step(rShoulder, pose.rUpperArm, Skeleton2D.LEN_UPPER_ARM * s)
        val rWrist = step(rElbow, pose.rForearm, Skeleton2D.LEN_FOREARM * s)

        val lHip = Vec2(pelvis0.x - hipHalf, pelvis0.y)
        val rHip = Vec2(pelvis0.x + hipHalf, pelvis0.y)
        val lKnee = step(lHip, pose.lThigh, Skeleton2D.LEN_THIGH * s)
        val lAnkle = step(lKnee, pose.lShin, Skeleton2D.LEN_SHIN * s)
        val rKnee = step(rHip, pose.rThigh, Skeleton2D.LEN_THIGH * s)
        val rAnkle = step(rKnee, pose.rShin, Skeleton2D.LEN_SHIN * s)

        val footAngleL = when (pose.facing) {
            Facing.SIDE_RIGHT -> 90f
            Facing.SIDE_LEFT -> -90f
            else -> -45f
        }
        val footAngleR = when (pose.facing) {
            Facing.SIDE_RIGHT -> 90f
            Facing.SIDE_LEFT -> -90f
            else -> 45f
        }
        val lFootTip0 = step(lAnkle, footAngleL, Skeleton2D.LEN_FOOT * s)
        val rFootTip0 = step(rAnkle, footAngleR, Skeleton2D.LEN_FOOT * s)

        val rawMap = linkedMapOf(
            JointId.PELVIS to pelvis0,
            JointId.LUMBAR to lumbar,
            JointId.CHEST to chest,
            JointId.NECK to neck,
            JointId.HEAD to head,
            JointId.L_SHOULDER to lShoulder,
            JointId.L_ELBOW to lElbow,
            JointId.L_WRIST to lWrist,
            JointId.R_SHOULDER to rShoulder,
            JointId.R_ELBOW to rElbow,
            JointId.R_WRIST to rWrist,
            JointId.L_HIP to lHip,
            JointId.L_KNEE to lKnee,
            JointId.L_ANKLE to lAnkle,
            JointId.R_HIP to rHip,
            JointId.R_KNEE to rKnee,
            JointId.R_ANKLE to rAnkle
        )

        var shiftY = 0f
        if (pose.autoGroundPin) {
            var lowestY = max(lFootTip0.y, rFootTip0.y)
            for (v in rawMap.values) {
                lowestY = max(lowestY, v.y)
            }
            shiftY = (groundY - 2.5f * s) - lowestY
        }

        val shifted = LinkedHashMap<JointId, Vec2>(rawMap.size)
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        val pad = Skeleton2D.LIMB_PAD * s
        val headR = Skeleton2D.HEAD_RADIUS * s

        for ((id, v0) in rawMap) {
            val v = Vec2(v0.x, v0.y + shiftY)
            shifted[id] = v
            val p = if (id == JointId.HEAD) headR + 1f * s else pad
            minX = min(minX, v.x - p)
            maxX = max(maxX, v.x + p)
            minY = min(minY, v.y - p)
            maxY = max(maxY, v.y + p)
        }
        val lFoot = Vec2(lFootTip0.x, lFootTip0.y + shiftY)
        val rFoot = Vec2(rFootTip0.x, rFootTip0.y + shiftY)
        minX = min(minX, min(lFoot.x - pad, rFoot.x - pad))
        maxX = max(maxX, max(lFoot.x + pad, rFoot.x + pad))
        maxY = max(maxY, max(lFoot.y + 2f * s, rFoot.y + 2f * s))

        return EvaluatedSkeleton(
            joints = shifted,
            lFootTip = lFoot,
            rFootTip = rFoot,
            facing = pose.facing,
            cueArrow = cueArrow,
            headRadius = headR,
            minX = minX,
            maxX = maxX,
            minY = minY,
            maxY = maxY
        )
    }

    fun lerpPose(a: Pose, b: Pose, t: Float): Pose = Pose(
        spine = lerpAngleDeg(a.spine, b.spine, t),
        chest = lerpAngleDeg(a.chest, b.chest, t),
        head = lerpAngleDeg(a.head, b.head, t),
        lUpperArm = lerpAngleDeg(a.lUpperArm, b.lUpperArm, t),
        lForearm = lerpAngleDeg(a.lForearm, b.lForearm, t),
        rUpperArm = lerpAngleDeg(a.rUpperArm, b.rUpperArm, t),
        rForearm = lerpAngleDeg(a.rForearm, b.rForearm, t),
        lThigh = lerpAngleDeg(a.lThigh, b.lThigh, t),
        lShin = lerpAngleDeg(a.lShin, b.lShin, t),
        rThigh = lerpAngleDeg(a.rThigh, b.rThigh, t),
        rShin = lerpAngleDeg(a.rShin, b.rShin, t),
        pelvisDx = a.pelvisDx + (b.pelvisDx - a.pelvisDx) * t,
        pelvisDy = a.pelvisDy + (b.pelvisDy - a.pelvisDy) * t,
        facing = if (t < 0.5f) a.facing else b.facing,
        autoGroundPin = a.autoGroundPin && b.autoGroundPin
    )

    fun lerpAngleDeg(fromDeg: Float, toDeg: Float, t: Float): Float {
        var delta = (toDeg - fromDeg) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return fromDeg + delta * t
    }

    fun applyEasing(t: Float, easing: Easing): Float {
        val x = t.coerceIn(0f, 1f)
        return when (easing) {
            Easing.LINEAR -> x
            Easing.EASE_IN_OUT_SINE -> (0.5 * (1.0 - cos(PI * x))).toFloat()
            Easing.EASE_IN_OUT_CUBIC -> if (x < 0.5f) 4f * x * x * x else {
                val f = -2f * x + 2f
                1f - (f * f * f) / 2f
            }
        }
    }

    private fun mirrorArrow(arrow: CueArrow): CueArrow = when (arrow) {
        CueArrow.LEFT -> CueArrow.RIGHT
        CueArrow.RIGHT -> CueArrow.LEFT
        CueArrow.ROTATE_CW -> CueArrow.ROTATE_CCW
        CueArrow.ROTATE_CCW -> CueArrow.ROTATE_CW
        else -> arrow
    }

    private fun step(origin: Vec2, angleDeg: Float, length: Float): Vec2 {
        val rad = angleDeg * (PI / 180.0)
        return Vec2(
            origin.x + (sin(rad) * length).toFloat(),
            origin.y + (cos(rad) * length).toFloat()
        )
    }
}
