package com.movecoach.rig

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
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
 * Mirroring across X negates every angle and [pelvisDx], swaps L/R limbs,
 * and flips `SIDE_RIGHT <-> SIDE_LEFT`.
 */
data class Pose(
    val spine: Float = 180f,
    val chest: Float = 180f,
    val head: Float = 180f,
    val lUpperArm: Float = -8f,
    val lForearm: Float = -3f,
    val rUpperArm: Float = 8f,
    val rForearm: Float = 3f,
    val lThigh: Float = -3f,
    val lShin: Float = 0f,
    val rThigh: Float = 3f,
    val rShin: Float = 0f,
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

data class ComicSample(
    val pose: Pose,
    val ghostPose: Pose?,
    val cueArrow: CueArrow,
    val inPeakHold: Boolean,
    val stepIndex: Int
)

data class StageFit(
    val scale: Float,
    val centerOffsetX: Float
)

data class EvaluatedSkeleton(
    val joints: Map<JointId, Vec2>,
    val lFootTip: Vec2,
    val rFootTip: Vec2,
    val facing: Facing,
    val cueArrow: CueArrow,
    val headRadius: Float,
    val headAngleDeg: Float,
    val scale: Float,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float
) {
    fun joint(id: JointId): Vec2 = joints.getValue(id)
}

/**
 * Handcrafted ~80 art-pixel RPG character proportions paired 1:1 with `28x28` [HeadSprites].
 * Exact integer upscaling (`2x..6x`) fills the `360x(600..800)` comic panel with zero mixels.
 */
object Skeleton2D {
    const val LEN_LUMBAR = 9.0f
    const val LEN_CHEST = 12.0f
    const val LEN_NECK = 3.5f
    const val LEN_HEAD_OFFSET = 13.0f
    const val HEAD_RADIUS = 13.5f

    const val LEN_UPPER_ARM = 12.5f
    const val LEN_FOREARM = 12.0f
    const val LEN_THIGH = 14.5f
    const val LEN_SHIN = 14.5f
    const val LEN_FOOT = 5.5f

    const val SHOULDER_HALF_W_FRONT = 10.5f
    const val SHOULDER_HALF_W_THREE_Q = 7.5f
    const val SHOULDER_HALF_W_SIDE = 1.5f

    const val HIP_HALF_W_FRONT = 4.45f
    const val HIP_HALF_W_THREE_Q = 2.85f
    const val HIP_HALF_W_SIDE = 0.6f

    const val LIMB_PAD = 5.5f
}

object PoseEvaluator {

    private const val GHOST_DELTA_THRESHOLD_DEG = 14f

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

    /**
     * Comic pose-to-pose stepped sampling.
     *
     * Holds cleanly on each key pose for 84% of the beat, snaps through one crisp
     * breakdown step (`t = 0.38`) in `0.84..0.92`, and locks onto the target pose in `0.92..1.0`.
     */
    fun sampleComic(
        choreography: MoveChoreography,
        cycleProgress: Float,
        mirroredRight: Boolean = false
    ): ComicSample {
        val frames = choreography.keyframes
        require(frames.isNotEmpty()) { "Choreography '${choreography.id}' has no keyframes" }
        val u = cycleProgress.coerceIn(0f, 1f)

        var segIndex = 0
        var prev = frames.first()
        var next = frames.last()
        for (i in 0 until frames.lastIndex) {
            val a = frames[i]
            val b = frames[i + 1]
            if (u >= a.t && u <= b.t) {
                segIndex = i
                prev = a
                next = b
                break
            }
        }

        val span = (next.t - prev.t)
        val rawT = if (span <= 1e-5f) 0f else ((u - prev.t) / span).coerceIn(0f, 1f)
        val steppedT = when {
            rawT < 0.84f -> 0f
            rawT < 0.92f -> 0.38f
            else -> 1f
        }
        val stepIndex = segIndex * 2 + (if (steppedT > 0f && steppedT < 1f) 1 else 0)
        val inPeakHold = steppedT == 0f && maxAngleDelta(prev.pose, frames.first().pose) > GHOST_DELTA_THRESHOLD_DEG

        val basePose = lerpPose(prev.pose, next.pose, steppedT)
        val startPose = frames.first().pose
        val hasGhost = maxAngleDelta(basePose, startPose) > GHOST_DELTA_THRESHOLD_DEG
        val rawArrow = if (steppedT < 1f) prev.cueArrow else next.cueArrow

        return if (mirroredRight && choreography.mirroredForRightSide) {
            ComicSample(
                pose = basePose.mirrorX(),
                ghostPose = if (hasGhost) startPose.mirrorX() else null,
                cueArrow = mirrorArrow(rawArrow),
                inPeakHold = inPeakHold,
                stepIndex = stepIndex
            )
        } else {
            ComicSample(
                pose = basePose,
                ghostPose = if (hasGhost) startPose else null,
                cueArrow = rawArrow,
                inPeakHold = inPeakHold,
                stepIndex = stepIndex
            )
        }
    }

    /**
     * Computes a continuous stage-filling scale (virtual pixels per skeleton unit) and
     * horizontal center offset across all keyframes of [choreography] (including prop
     * clearances for WALL/DESK/CHAIR).
     *
     * Because [com.movecoach.render.RigRasterizer] blits at a fixed crisp `ART_PIXEL_SCALE = 2`
     * (1 art-pixel = 2x2 virtual pixels), continuous `fitScale` eliminates integer-step
     * underfill while keeping every rendered art-pixel razor-sharp with zero blur.
     */
    fun computeFitTransform(
        choreography: MoveChoreography,
        availW: Float,
        availH: Float,
        mirroredRight: Boolean = false
    ): StageFit {
        var uMinX = Float.POSITIVE_INFINITY
        var uMaxX = Float.NEGATIVE_INFINITY
        var uMinY = Float.POSITIVE_INFINITY
        var uMaxY = Float.NEGATIVE_INFINITY

        val applyMirror = mirroredRight && choreography.mirroredForRightSide
        val groundY = 0f

        for (kf in choreography.keyframes) {
            val pose = if (applyMirror) kf.pose.mirrorX() else kf.pose
            val skel = evaluate(pose, 0f, groundY, CueArrow.NONE, scale = 1f)
            uMinX = min(uMinX, skel.minX)
            uMaxX = max(uMaxX, skel.maxX)
            uMinY = min(uMinY, skel.minY)
            uMaxY = max(uMaxY, skel.maxY)
        }

        val dx = if (applyMirror) -choreography.propOffsetX else choreography.propOffsetX
        when (choreography.prop) {
            StageProp.WALL -> {
                val wx0 = if (dx >= 0f) dx else dx - 11f
                val wx1 = if (dx >= 0f) dx + 11f else dx
                uMinX = min(uMinX, wx0)
                uMaxX = max(uMaxX, wx1)
            }
            StageProp.DESK -> {
                val dx0 = if (dx >= 0f) dx - 6f else dx - 30f
                val dx1 = dx0 + 36f
                uMinX = min(uMinX, dx0)
                uMaxX = max(uMaxX, dx1)
            }
            StageProp.CHAIR, StageProp.EYE_TARGET, StageProp.BREATH_BOX -> {
                uMinX = min(uMinX, -18f)
                uMaxX = max(uMaxX, 18f)
            }
            else -> Unit
        }

        val rawW = (uMaxX - uMinX).coerceAtLeast(20f)
        val rawH = (uMaxY - uMinY).coerceAtLeast(32f)
        val scaleW = (availW * 0.90f) / rawW
        val scaleH = (availH * 0.92f) / rawH
        val intScale = floor(min(scaleW, scaleH)).toInt().coerceIn(2, 6)
        val fitScale = intScale.toFloat()
        val centerOffsetX = -0.5f * (uMinX + uMaxX) * fitScale
        return StageFit(scale = fitScale, centerOffsetX = centerOffsetX)
    }

    fun evaluate(
        pose: Pose,
        centerX: Float,
        groundY: Float,
        cueArrow: CueArrow = CueArrow.NONE,
        scale: Float = 1f
    ): EvaluatedSkeleton {
        val s = scale
        // Unpinned standing baseline: thigh(14.5) + shin(14.5) + flat shoe pad(5.0) = 34.0
        val pelvis0 = Vec2(centerX + pose.pelvisDx * s, groundY - 34.0f * s + pose.pelvisDy * s)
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

        val lShoulder = Vec2(chest.x - shoulderHalf, chest.y + 0.5f * s)
        val rShoulder = Vec2(chest.x + shoulderHalf, chest.y + 0.5f * s)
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

        // Flat grounded feet (no ballet dancer toes!)
        val footAngleL = when (pose.facing) {
            Facing.SIDE_RIGHT -> 90f
            Facing.SIDE_LEFT -> -90f
            else -> -90f
        }
        val footAngleR = when (pose.facing) {
            Facing.SIDE_RIGHT -> 90f
            Facing.SIDE_LEFT -> -90f
            else -> 90f
        }
        val footLen = when (pose.facing) {
            Facing.SIDE_RIGHT, Facing.SIDE_LEFT -> Skeleton2D.LEN_FOOT
            else -> 3.6f
        } * s
        val lFootTip0 = step(lAnkle, footAngleL, footLen)
        val rFootTip0 = step(rAnkle, footAngleR, footLen)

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
            for ((id, v) in rawMap) {
                val drop = if (id == JointId.HEAD) Skeleton2D.HEAD_RADIUS * s else 0f
                lowestY = max(lowestY, v.y + drop)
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
            val p = if (id == JointId.HEAD) headR + 1.5f * s else pad
            minX = min(minX, v.x - p)
            maxX = max(maxX, v.x + p)
            minY = min(minY, v.y - p)
            maxY = max(maxY, v.y + p)
        }
        val lFoot = Vec2(lFootTip0.x, lFootTip0.y + shiftY)
        val rFoot = Vec2(rFootTip0.x, rFootTip0.y + shiftY)
        minX = min(minX, min(lFoot.x - pad, rFoot.x - pad))
        maxX = max(maxX, max(lFoot.x + pad, rFoot.x + pad))
        maxY = max(maxY, max(lFoot.y + 2.5f * s, rFoot.y + 2.5f * s))

        return EvaluatedSkeleton(
            joints = shifted,
            lFootTip = lFoot,
            rFootTip = rFoot,
            facing = pose.facing,
            cueArrow = cueArrow,
            headRadius = headR,
            headAngleDeg = pose.head,
            scale = s,
            minX = minX,
            maxX = maxX,
            minY = minY,
            maxY = maxY
        )
    }

    fun maxAngleDelta(a: Pose, b: Pose): Float {
        fun d(x: Float, y: Float): Float {
            var delta = (y - x) % 360f
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            return abs(delta)
        }
        return maxOf(
            d(a.spine, b.spine),
            d(a.chest, b.chest),
            d(a.head, b.head),
            d(a.lUpperArm, b.lUpperArm),
            d(a.lForearm, b.lForearm),
            d(a.rUpperArm, b.rUpperArm),
            d(a.rForearm, b.rForearm),
            d(a.lThigh, b.lThigh),
            d(a.lShin, b.lShin),
            d(a.rThigh, b.rThigh),
            d(a.rShin, b.rShin)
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
