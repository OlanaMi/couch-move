package com.movecoach.core

/**
 * Curated library of 28 desk micro-break movements spanning all 7 body zones,
 * 3 posture modes (seated, standing, floor), and 3 modalities (mobility, strength, reset).
 *
 * Titles are <= 22 chars and cues are <= 46 chars so they fit cleanly on the 180px portrait UI.
 */
object MoveCatalog {
    val ALL: List<MoveSpec> = listOf(
        // --- 8 SEATED ---
        MoveSpec(
            id = "chin_tuck",
            name = "CHIN TUCKS",
            zone = BodyZone.NECK,
            posture = PostureCategory.SEATED,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.Reps(count = 10, secPerRep = 4),
            cue = "Glide head straight back. Hold 2s."
        ),
        MoveSpec(
            id = "neck_tilt",
            name = "LATERAL NECK TILT",
            zone = BodyZone.NECK,
            posture = PostureCategory.SEATED,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 25),
            cue = "Ear to shoulder. Keep opposite low."
        ),
        MoveSpec(
            id = "shoulder_rolls",
            name = "SHOULDER ROLLS",
            zone = BodyZone.SHOULDERS_CHEST,
            posture = PostureCategory.SEATED,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.Reps(count = 12, secPerRep = 3),
            cue = "Big slow backward circles. Unclench jaw."
        ),
        MoveSpec(
            id = "wrist_flexor",
            name = "WRIST FLEXOR STRETCH",
            zone = BodyZone.WRISTS_FOREARMS,
            posture = PostureCategory.SEATED,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 20),
            cue = "Elbow straight. Pull fingers gently back."
        ),
        MoveSpec(
            id = "prayer_wrist",
            name = "PRAYER WRIST PRESS",
            zone = BodyZone.WRISTS_FOREARMS,
            posture = PostureCategory.SEATED,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.Hold(durationSec = 35),
            cue = "Palms together. Lower hands slowly."
        ),
        MoveSpec(
            id = "seated_twist",
            name = "SEATED SPINE TWIST",
            zone = BodyZone.THORACIC_SPINE,
            posture = PostureCategory.SEATED,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 25),
            cue = "Tall spine. Turn ribs, hips forward."
        ),
        MoveSpec(
            id = "seated_chest_open",
            name = "SEATED CHEST OPENER",
            zone = BodyZone.SHOULDERS_CHEST,
            posture = PostureCategory.SEATED,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.Hold(durationSec = 35),
            cue = "Clasp behind. Lift sternum up."
        ),
        MoveSpec(
            id = "figure_four_seated",
            name = "SEATED FIGURE-4",
            zone = BodyZone.HIPS_GLUTES,
            posture = PostureCategory.SEATED,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 25),
            cue = "Ankle on knee. Hinge chest flat."
        ),

        // --- 8 STANDING MOBILITY ---
        MoveSpec(
            id = "wall_pec_stretch",
            name = "WALL PEC OPENER",
            zone = BodyZone.SHOULDERS_CHEST,
            posture = PostureCategory.STANDING,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 25),
            cue = "Forearm on wall. Rotate chest away."
        ),
        MoveSpec(
            id = "thoracic_windmill",
            name = "THORACIC WINDMILLS",
            zone = BodyZone.THORACIC_SPINE,
            posture = PostureCategory.STANDING,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 25),
            cue = "Hips square. Follow top hand with eyes."
        ),
        MoveSpec(
            id = "standing_hip_flexor",
            name = "HIP FLEXOR LUNGE",
            zone = BodyZone.HIPS_GLUTES,
            posture = PostureCategory.STANDING,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 25),
            cue = "Tuck tailbone under. Squeeze rear glute."
        ),
        MoveSpec(
            id = "hamstring_hinge",
            name = "HAMSTRING HINGE",
            zone = BodyZone.LEGS_ANKLES,
            posture = PostureCategory.STANDING,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 25),
            cue = "Front heel down. Hinge back, flat spine."
        ),
        MoveSpec(
            id = "standing_quad",
            name = "STANDING QUAD PULL",
            zone = BodyZone.HIPS_GLUTES,
            posture = PostureCategory.STANDING,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 25),
            cue = "Knees together. Gently tuck pelvis."
        ),
        MoveSpec(
            id = "wall_calf_stretch",
            name = "WALL CALF STRETCH",
            zone = BodyZone.LEGS_ANKLES,
            posture = PostureCategory.STANDING,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 25),
            cue = "Back heel glued down. Straight rear knee."
        ),
        MoveSpec(
            id = "overhead_side_bend",
            name = "OVERHEAD SIDE BEND",
            zone = BodyZone.THORACIC_SPINE,
            posture = PostureCategory.STANDING,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 20),
            cue = "Reach tall first. Lean side to side."
        ),
        MoveSpec(
            id = "ankle_circles",
            name = "ANKLE CIRCLES",
            zone = BodyZone.LEGS_ANKLES,
            posture = PostureCategory.STANDING,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.BilateralHold(secPerSide = 20),
            cue = "Slow full circles. Both directions."
        ),

        // --- 6 STANDING MICRO-STRENGTH ---
        MoveSpec(
            id = "air_squats",
            name = "AIR SQUATS",
            zone = BodyZone.LEGS_ANKLES,
            posture = PostureCategory.STANDING,
            modality = MoveModality.STRENGTH,
            pacing = MovePacing.Reps(count = 12, secPerRep = 4),
            cue = "Hips back and down. Chest proud."
        ),
        MoveSpec(
            id = "calf_raises",
            name = "CALF RAISES",
            zone = BodyZone.LEGS_ANKLES,
            posture = PostureCategory.STANDING,
            modality = MoveModality.STRENGTH,
            pacing = MovePacing.Reps(count = 15, secPerRep = 3),
            cue = "Rise high. Control the slow lower."
        ),
        MoveSpec(
            id = "desk_pushups",
            name = "DESK PUSHUPS",
            zone = BodyZone.SHOULDERS_CHEST,
            posture = PostureCategory.STANDING,
            modality = MoveModality.STRENGTH,
            pacing = MovePacing.Reps(count = 10, secPerRep = 4),
            cue = "Rigid plank body. Elbows at 45 deg."
        ),
        MoveSpec(
            id = "reverse_lunges",
            name = "REVERSE LUNGES",
            zone = BodyZone.HIPS_GLUTES,
            posture = PostureCategory.STANDING,
            modality = MoveModality.STRENGTH,
            pacing = MovePacing.Reps(count = 10, secPerRep = 4),
            cue = "Step back softly. Drive front heel."
        ),
        MoveSpec(
            id = "wall_angels",
            name = "WALL ANGELS",
            zone = BodyZone.THORACIC_SPINE,
            posture = PostureCategory.STANDING,
            modality = MoveModality.STRENGTH,
            pacing = MovePacing.Reps(count = 10, secPerRep = 4),
            cue = "Ribs down. Slide arms tall along wall."
        ),
        MoveSpec(
            id = "good_mornings",
            name = "HIP GOOD MORNINGS",
            zone = BodyZone.HIPS_GLUTES,
            posture = PostureCategory.STANDING,
            modality = MoveModality.STRENGTH,
            pacing = MovePacing.Reps(count = 12, secPerRep = 4),
            cue = "Soft knees. Push hips back, flat back."
        ),

        // --- 4 FLOOR MAT ---
        MoveSpec(
            id = "cat_cow",
            name = "CAT-COW FLOW",
            zone = BodyZone.THORACIC_SPINE,
            posture = PostureCategory.FLOOR,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.Reps(count = 8, secPerRep = 5),
            cue = "Inhale arch chest. Exhale round spine."
        ),
        MoveSpec(
            id = "glute_bridge",
            name = "GLUTE BRIDGE",
            zone = BodyZone.HIPS_GLUTES,
            posture = PostureCategory.FLOOR,
            modality = MoveModality.STRENGTH,
            pacing = MovePacing.Reps(count = 10, secPerRep = 4),
            cue = "Drive heels down. Squeeze top for 1s."
        ),
        MoveSpec(
            id = "childs_pose",
            name = "CHILD'S POSE",
            zone = BodyZone.THORACIC_SPINE,
            posture = PostureCategory.FLOOR,
            modality = MoveModality.MOBILITY,
            pacing = MovePacing.Hold(durationSec = 45),
            cue = "Hips to heels. Breathe into low ribs."
        ),
        MoveSpec(
            id = "plank_hold",
            name = "FOREARM PLANK",
            zone = BodyZone.SHOULDERS_CHEST,
            posture = PostureCategory.FLOOR,
            modality = MoveModality.STRENGTH,
            pacing = MovePacing.Hold(durationSec = 35),
            cue = "Straight line. Brace abs and glutes."
        ),

        // --- 2 EYES & BREATH ---
        MoveSpec(
            id = "eye_20_20_20",
            name = "20-20-20 EYE RESET",
            zone = BodyZone.EYES_BREATH,
            posture = PostureCategory.SEATED,
            modality = MoveModality.RESET,
            pacing = MovePacing.Hold(durationSec = 25),
            cue = "Look 6m away. Blink slowly and soften."
        ),
        MoveSpec(
            id = "box_breathing",
            name = "BOX BREATHING",
            zone = BodyZone.EYES_BREATH,
            posture = PostureCategory.SEATED,
            modality = MoveModality.RESET,
            pacing = MovePacing.BreathCycles(
                cycles = 3,
                inhaleSec = 4,
                holdInSec = 4,
                exhaleSec = 4,
                holdOutSec = 4
            ),
            cue = "4s in, 4s hold, 4s out, 4s hold."
        )
    )

    fun byId(id: String): MoveSpec? = ALL.firstOrNull { it.id == id }
}
