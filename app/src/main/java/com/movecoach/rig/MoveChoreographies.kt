package com.movecoach.rig

/**
 * Declarative keyframe choreographies for all 28 movements in [com.movecoach.core.MoveCatalog]
 * plus ambient `idle_breathe` and `celebrate` sequences.
 *
 * Angle reminder: `0 = down`, `+90 = right`, `-90 = left`, `180 = up`.
 */
object MoveChoreographies {

    private fun seatedBase(facing: Facing = Facing.FRONT) = Pose(
        spine = 180f, chest = 180f, head = 180f,
        lUpperArm = -10f, lForearm = -4f,
        rUpperArm = 10f, rForearm = 4f,
        lThigh = -88f, lShin = 0f,
        rThigh = 88f, rShin = 0f,
        facing = facing
    )

    private fun seatedSide() = Pose(
        spine = 180f, chest = 180f, head = 180f,
        lUpperArm = 18f, lForearm = 82f,
        rUpperArm = 18f, rForearm = 82f,
        lThigh = 90f, lShin = 0f,
        rThigh = 90f, rShin = 0f,
        facing = Facing.SIDE_RIGHT
    )

    val IDLE_BREATHE = MoveChoreography(
        id = "idle_breathe",
        prop = StageProp.NONE,
        focusJoint = JointId.CHEST,
        cycleSec = 7.0f,
        mirroredForRightSide = false,
        keyframes = listOf(
            Keyframe(0f, Pose(lUpperArm = -9f, lForearm = -3f, rUpperArm = 9f, rForearm = 3f, lThigh = -2f, lShin = 0f, rThigh = 2f, rShin = 0f)),
            Keyframe(0.5f, Pose(head = 179f, lUpperArm = -12f, lForearm = -5f, rUpperArm = 12f, rForearm = 5f, lThigh = -2f, lShin = 0f, rThigh = 2f, rShin = 0f, pelvisDy = -0.4f)),
            Keyframe(1f, Pose(lUpperArm = -9f, lForearm = -3f, rUpperArm = 9f, rForearm = 3f, lThigh = -2f, lShin = 0f, rThigh = 2f, rShin = 0f))
        )
    )

    val CELEBRATE = MoveChoreography(
        id = "celebrate",
        prop = StageProp.NONE,
        focusJoint = JointId.CHEST,
        cycleSec = 1.6f,
        mirroredForRightSide = false,
        keyframes = listOf(
            Keyframe(0f, Pose(lUpperArm = -150f, lForearm = -170f, rUpperArm = 150f, rForearm = 170f), CueArrow.UP),
            Keyframe(0.5f, Pose(lUpperArm = -168f, lForearm = -175f, rUpperArm = 168f, rForearm = 175f, pelvisDy = -4f), CueArrow.UP),
            Keyframe(1f, Pose(lUpperArm = -150f, lForearm = -170f, rUpperArm = 150f, rForearm = 170f))
        )
    )

    private val ALL_LIST: List<MoveChoreography> = listOf(
        // --- 8 SEATED ---
        MoveChoreography(
            id = "chin_tuck",
            prop = StageProp.CHAIR,
            focusJoint = JointId.NECK,
            cycleSec = 4f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, seatedSide().copy(head = 162f), CueArrow.LEFT),
                Keyframe(0.35f, seatedSide().copy(head = -172f, chest = 180f), CueArrow.LEFT),
                Keyframe(0.7f, seatedSide().copy(head = -172f, chest = 180f)),
                Keyframe(1f, seatedSide().copy(head = 162f))
            )
        ),
        MoveChoreography(
            id = "neck_tilt",
            prop = StageProp.CHAIR,
            focusJoint = JointId.NECK,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, seatedBase().copy(head = 180f), CueArrow.LEFT),
                Keyframe(0.35f, seatedBase().copy(head = -142f, lUpperArm = -115f, lForearm = 85f, rUpperArm = 12f, rForearm = 6f), CueArrow.LEFT),
                Keyframe(0.8f, seatedBase().copy(head = -142f, lUpperArm = -115f, lForearm = 85f, rUpperArm = 12f, rForearm = 6f)),
                Keyframe(1f, seatedBase().copy(head = 180f))
            )
        ),
        MoveChoreography(
            id = "shoulder_rolls",
            prop = StageProp.CHAIR,
            focusJoint = JointId.R_SHOULDER,
            cycleSec = 3f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, seatedBase().copy(lUpperArm = -18f, lForearm = -20f, rUpperArm = 18f, rForearm = 20f), CueArrow.ROTATE_CW),
                Keyframe(0.33f, seatedBase().copy(lUpperArm = -34f, lForearm = -10f, rUpperArm = 34f, rForearm = 10f, chest = 180f), CueArrow.UP),
                Keyframe(0.66f, seatedBase().copy(lUpperArm = -26f, lForearm = -6f, rUpperArm = 26f, rForearm = 6f), CueArrow.DOWN),
                Keyframe(1f, seatedBase().copy(lUpperArm = -18f, lForearm = -20f, rUpperArm = 18f, rForearm = 20f))
            )
        ),
        MoveChoreography(
            id = "wrist_flexor",
            prop = StageProp.CHAIR,
            focusJoint = JointId.R_WRIST,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, seatedSide().copy(lUpperArm = 88f, lForearm = 92f, rUpperArm = 60f, rForearm = 96f), CueArrow.LEFT),
                Keyframe(0.5f, seatedSide().copy(lUpperArm = 90f, lForearm = 110f, rUpperArm = 62f, rForearm = 104f), CueArrow.LEFT),
                Keyframe(1f, seatedSide().copy(lUpperArm = 88f, lForearm = 92f, rUpperArm = 60f, rForearm = 96f))
            )
        ),
        MoveChoreography(
            id = "prayer_wrist",
            prop = StageProp.CHAIR,
            focusJoint = JointId.L_WRIST,
            cycleSec = 4f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, seatedBase().copy(lUpperArm = -10f, lForearm = 108f, rUpperArm = 10f, rForearm = -108f), CueArrow.DOWN),
                Keyframe(0.5f, seatedBase().copy(lUpperArm = -16f, lForearm = 84f, rUpperArm = 16f, rForearm = -84f), CueArrow.DOWN),
                Keyframe(1f, seatedBase().copy(lUpperArm = -10f, lForearm = 108f, rUpperArm = 10f, rForearm = -108f))
            )
        ),
        MoveChoreography(
            id = "seated_twist",
            prop = StageProp.CHAIR,
            focusJoint = JointId.CHEST,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, seatedBase(), CueArrow.ROTATE_CCW),
                Keyframe(0.4f, seatedBase(Facing.THREE_QUARTER).copy(chest = 178f, head = 174f, lUpperArm = 20f, lForearm = 48f, rUpperArm = 24f, rForearm = 16f), CueArrow.RIGHT),
                Keyframe(0.8f, seatedBase(Facing.THREE_QUARTER).copy(chest = 178f, head = 174f, lUpperArm = 20f, lForearm = 48f, rUpperArm = 24f, rForearm = 16f)),
                Keyframe(1f, seatedBase())
            )
        ),
        MoveChoreography(
            id = "seated_chest_open",
            prop = StageProp.CHAIR,
            focusJoint = JointId.CHEST,
            cycleSec = 4f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, seatedSide().copy(spine = 175f, chest = 175f, head = 175f, lUpperArm = 15f, lForearm = 70f, rUpperArm = 15f, rForearm = 70f), CueArrow.EXPAND),
                Keyframe(0.5f, seatedSide().copy(spine = 178f, chest = -168f, head = -168f, lUpperArm = -42f, lForearm = -25f, rUpperArm = -42f, rForearm = -25f), CueArrow.EXPAND),
                Keyframe(1f, seatedSide().copy(spine = 175f, chest = 175f, head = 175f, lUpperArm = 15f, lForearm = 70f, rUpperArm = 15f, rForearm = 70f))
            )
        ),
        MoveChoreography(
            id = "figure_four_seated",
            prop = StageProp.CHAIR,
            focusJoint = JointId.L_HIP,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, seatedBase().copy(lThigh = -70f, lShin = 72f, rThigh = 86f, rShin = 0f), CueArrow.DOWN),
                Keyframe(0.5f, seatedBase().copy(spine = 162f, chest = 160f, head = 165f, lThigh = -70f, lShin = 72f, rThigh = 86f, rShin = 0f, lUpperArm = -22f, lForearm = 52f, rUpperArm = 22f, rForearm = -52f), CueArrow.DOWN),
                Keyframe(1f, seatedBase().copy(lThigh = -70f, lShin = 72f, rThigh = 86f, rShin = 0f))
            )
        ),

        // --- 8 STANDING MOBILITY ---
        MoveChoreography(
            id = "wall_pec_stretch",
            prop = StageProp.WALL,
            propOffsetX = 18f,
            focusJoint = JointId.R_SHOULDER,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, lUpperArm = 4f, lForearm = 2f, rUpperArm = 90f, rForearm = 175f, lThigh = 12f, lShin = 4f, rThigh = -10f, rShin = -10f), CueArrow.EXPAND),
                Keyframe(0.5f, Pose(facing = Facing.THREE_QUARTER, chest = -170f, lUpperArm = -22f, lForearm = -10f, rUpperArm = 94f, rForearm = 178f, lThigh = -10f, lShin = -4f, rThigh = 12f, rShin = 4f), CueArrow.LEFT),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, lUpperArm = 4f, lForearm = 2f, rUpperArm = 90f, rForearm = 175f, lThigh = 12f, lShin = 4f, rThigh = -10f, rShin = -10f))
            )
        ),
        MoveChoreography(
            id = "thoracic_windmill",
            prop = StageProp.NONE,
            focusJoint = JointId.CHEST,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, Pose(spine = 174f, chest = 165f, head = 160f, lUpperArm = -14f, lForearm = -4f, rUpperArm = -52f, rForearm = -82f, lThigh = -14f, lShin = -4f, rThigh = 14f, rShin = 4f), CueArrow.ROTATE_CW),
                Keyframe(0.45f, Pose(spine = 178f, chest = -162f, head = -158f, lUpperArm = -14f, lForearm = -4f, rUpperArm = 165f, rForearm = 172f, lThigh = -14f, lShin = -4f, rThigh = 14f, rShin = 4f), CueArrow.UP),
                Keyframe(0.8f, Pose(spine = 178f, chest = -162f, head = -158f, lUpperArm = -14f, lForearm = -4f, rUpperArm = 165f, rForearm = 172f, lThigh = -14f, lShin = -4f, rThigh = 14f, rShin = 4f)),
                Keyframe(1f, Pose(spine = 174f, chest = 165f, head = 160f, lUpperArm = -14f, lForearm = -4f, rUpperArm = -52f, rForearm = -82f, lThigh = -14f, lShin = -4f, rThigh = 14f, rShin = 4f))
            )
        ),
        MoveChoreography(
            id = "standing_hip_flexor",
            prop = StageProp.NONE,
            focusJoint = JointId.R_HIP,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, lThigh = 36f, lShin = 2f, rThigh = -28f, rShin = -30f, lUpperArm = -26f, lForearm = 26f, rUpperArm = -28f, rForearm = 28f), CueArrow.RIGHT),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, spine = -175f, chest = -172f, lThigh = 44f, lShin = 0f, rThigh = -38f, rShin = -38f, lUpperArm = -26f, lForearm = 26f, rUpperArm = -30f, rForearm = 30f), CueArrow.RIGHT),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, lThigh = 36f, lShin = 2f, rThigh = -28f, rShin = -30f, lUpperArm = -26f, lForearm = 26f, rUpperArm = -28f, rForearm = 28f))
            )
        ),
        MoveChoreography(
            id = "hamstring_hinge",
            prop = StageProp.NONE,
            focusJoint = JointId.L_KNEE,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, spine = 152f, chest = 148f, head = 155f, lThigh = 26f, lShin = 26f, rThigh = 18f, rShin = -36f, lUpperArm = 16f, lForearm = 40f, rUpperArm = 10f, rForearm = 32f), CueArrow.DOWN),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, spine = 122f, chest = 118f, head = 126f, lThigh = 32f, lShin = 32f, rThigh = 22f, rShin = -38f, lUpperArm = 20f, lForearm = 52f, rUpperArm = 14f, rForearm = 42f), CueArrow.DOWN),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, spine = 152f, chest = 148f, head = 155f, lThigh = 26f, lShin = 26f, rThigh = 18f, rShin = -36f, lUpperArm = 16f, lForearm = 40f, rUpperArm = 10f, rForearm = 32f))
            )
        ),
        MoveChoreography(
            id = "standing_quad",
            prop = StageProp.NONE,
            focusJoint = JointId.R_HIP,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, lThigh = 2f, lShin = 0f, rThigh = -8f, rShin = -148f, lUpperArm = 24f, lForearm = 44f, rUpperArm = -18f, rForearm = -34f), CueArrow.UP),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, lThigh = 2f, lShin = 0f, rThigh = -16f, rShin = -156f, lUpperArm = 30f, lForearm = 52f, rUpperArm = -12f, rForearm = -42f), CueArrow.UP),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, lThigh = 2f, lShin = 0f, rThigh = -8f, rShin = -148f, lUpperArm = 24f, lForearm = 44f, rUpperArm = -18f, rForearm = -34f))
            )
        ),
        MoveChoreography(
            id = "wall_calf_stretch",
            prop = StageProp.WALL,
            propOffsetX = 30f,
            focusJoint = JointId.R_ANKLE,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, spine = 164f, chest = 164f, head = 168f, lUpperArm = 108f, lForearm = 112f, rUpperArm = 104f, rForearm = 108f, lThigh = 28f, lShin = 0f, rThigh = -26f, rShin = -26f), CueArrow.RIGHT),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, spine = 152f, chest = 152f, head = 158f, lUpperArm = 102f, lForearm = 118f, rUpperArm = 98f, rForearm = 114f, lThigh = 42f, lShin = 0f, rThigh = -30f, rShin = -30f), CueArrow.RIGHT),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, spine = 164f, chest = 164f, head = 168f, lUpperArm = 108f, lForearm = 112f, rUpperArm = 104f, rForearm = 108f, lThigh = 28f, lShin = 0f, rThigh = -26f, rShin = -26f))
            )
        ),
        MoveChoreography(
            id = "overhead_side_bend",
            prop = StageProp.NONE,
            focusJoint = JointId.LUMBAR,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, Pose(lUpperArm = -168f, lForearm = -176f, rUpperArm = 168f, rForearm = 176f, lThigh = -10f, rThigh = 10f), CueArrow.RIGHT),
                Keyframe(0.45f, Pose(spine = 162f, chest = 148f, head = 144f, lUpperArm = 156f, lForearm = 136f, rUpperArm = 142f, rForearm = 128f, lThigh = -10f, rThigh = 10f), CueArrow.RIGHT),
                Keyframe(0.8f, Pose(spine = 162f, chest = 148f, head = 144f, lUpperArm = 156f, lForearm = 136f, rUpperArm = 142f, rForearm = 128f, lThigh = -10f, rThigh = 10f)),
                Keyframe(1f, Pose(lUpperArm = -168f, lForearm = -176f, rUpperArm = 168f, rForearm = 176f, lThigh = -10f, rThigh = 10f))
            )
        ),
        MoveChoreography(
            id = "ankle_circles",
            prop = StageProp.NONE,
            focusJoint = JointId.R_ANKLE,
            cycleSec = 3f,
            keyframes = listOf(
                Keyframe(0f, Pose(lThigh = -4f, lShin = 0f, rThigh = 22f, rShin = -12f, lUpperArm = -34f, lForearm = -20f, rUpperArm = 34f, rForearm = 20f), CueArrow.ROTATE_CW),
                Keyframe(0.33f, Pose(lThigh = -4f, lShin = 0f, rThigh = 28f, rShin = -26f, lUpperArm = -34f, lForearm = -20f, rUpperArm = 34f, rForearm = 20f), CueArrow.ROTATE_CW),
                Keyframe(0.66f, Pose(lThigh = -4f, lShin = 0f, rThigh = 20f, rShin = -2f, lUpperArm = -34f, lForearm = -20f, rUpperArm = 34f, rForearm = 20f), CueArrow.ROTATE_CW),
                Keyframe(1f, Pose(lThigh = -4f, lShin = 0f, rThigh = 22f, rShin = -12f, lUpperArm = -34f, lForearm = -20f, rUpperArm = 34f, rForearm = 20f))
            )
        ),

        // --- 6 STANDING MICRO-STRENGTH ---
        MoveChoreography(
            id = "air_squats",
            prop = StageProp.NONE,
            focusJoint = JointId.L_KNEE,
            cycleSec = 4f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, lUpperArm = 8f, lForearm = 14f, rUpperArm = 8f, rForearm = 14f, lThigh = 4f, lShin = 0f, rThigh = 4f, rShin = 0f), CueArrow.DOWN),
                Keyframe(0.45f, Pose(facing = Facing.SIDE_RIGHT, spine = 144f, chest = 146f, head = 160f, lUpperArm = 92f, lForearm = 96f, rUpperArm = 90f, rForearm = 94f, lThigh = 86f, lShin = -18f, rThigh = 84f, rShin = -16f), CueArrow.UP),
                Keyframe(0.6f, Pose(facing = Facing.SIDE_RIGHT, spine = 144f, chest = 146f, head = 160f, lUpperArm = 92f, lForearm = 96f, rUpperArm = 90f, rForearm = 94f, lThigh = 86f, lShin = -18f, rThigh = 84f, rShin = -16f), CueArrow.UP),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, lUpperArm = 8f, lForearm = 14f, rUpperArm = 8f, rForearm = 14f, lThigh = 4f, lShin = 0f, rThigh = 4f, rShin = 0f))
            )
        ),
        MoveChoreography(
            id = "calf_raises",
            prop = StageProp.NONE,
            focusJoint = JointId.L_ANKLE,
            cycleSec = 3f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, Pose(lUpperArm = -12f, lForearm = -5f, rUpperArm = 12f, rForearm = 5f, lThigh = -2f, rThigh = 2f), CueArrow.UP),
                Keyframe(0.45f, Pose(lUpperArm = -16f, lForearm = -6f, rUpperArm = 16f, rForearm = 6f, lThigh = -2f, rThigh = 2f, pelvisDy = -6.5f, autoGroundPin = false), CueArrow.DOWN),
                Keyframe(1f, Pose(lUpperArm = -12f, lForearm = -5f, rUpperArm = 12f, rForearm = 5f, lThigh = -2f, rThigh = 2f))
            )
        ),
        MoveChoreography(
            id = "desk_pushups",
            prop = StageProp.DESK,
            propOffsetX = 28f,
            focusJoint = JointId.L_ELBOW,
            cycleSec = 4f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, spine = 144f, chest = 144f, head = 148f, lUpperArm = 62f, lForearm = 64f, rUpperArm = 60f, rForearm = 62f, lThigh = -34f, lShin = -34f, rThigh = -34f, rShin = -34f), CueArrow.DOWN),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, spine = 132f, chest = 132f, head = 136f, lUpperArm = -18f, lForearm = 76f, rUpperArm = -18f, rForearm = 76f, lThigh = -44f, lShin = -44f, rThigh = -44f, rShin = -44f), CueArrow.UP),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, spine = 144f, chest = 144f, head = 148f, lUpperArm = 62f, lForearm = 64f, rUpperArm = 60f, rForearm = 62f, lThigh = -34f, lShin = -34f, rThigh = -34f, rShin = -34f))
            )
        ),
        MoveChoreography(
            id = "reverse_lunges",
            prop = StageProp.NONE,
            focusJoint = JointId.L_HIP,
            cycleSec = 4f,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, lUpperArm = 10f, rUpperArm = -10f, lThigh = 4f, lShin = 0f, rThigh = -4f, rShin = -4f), CueArrow.DOWN),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, spine = 176f, chest = 176f, lThigh = 82f, lShin = 2f, rThigh = -12f, rShin = -86f, lUpperArm = -22f, lForearm = 62f, rUpperArm = 26f, rForearm = 78f), CueArrow.UP),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, lUpperArm = 10f, rUpperArm = -10f, lThigh = 4f, lShin = 0f, rThigh = -4f, rShin = -4f))
            )
        ),
        MoveChoreography(
            id = "wall_angels",
            prop = StageProp.NONE,
            focusJoint = JointId.R_SHOULDER,
            cycleSec = 4f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, Pose(lUpperArm = -88f, lForearm = -176f, rUpperArm = 88f, rForearm = 176f, lThigh = -8f, rThigh = 8f), CueArrow.UP),
                Keyframe(0.5f, Pose(lUpperArm = -148f, lForearm = -178f, rUpperArm = 148f, rForearm = 178f, lThigh = -8f, rThigh = 8f), CueArrow.DOWN),
                Keyframe(1f, Pose(lUpperArm = -88f, lForearm = -176f, rUpperArm = 88f, rForearm = 176f, lThigh = -8f, rThigh = 8f))
            )
        ),
        MoveChoreography(
            id = "good_mornings",
            prop = StageProp.NONE,
            focusJoint = JointId.LUMBAR,
            cycleSec = 4f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, lUpperArm = -24f, lForearm = 26f, rUpperArm = -24f, rForearm = 26f, lThigh = 2f, rThigh = 2f), CueArrow.DOWN),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, spine = 108f, chest = 104f, head = 110f, lUpperArm = -104f, lForearm = -50f, rUpperArm = -104f, rForearm = -50f, lThigh = -6f, lShin = -14f, rThigh = -6f, rShin = -14f), CueArrow.UP),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, lUpperArm = -24f, lForearm = 26f, rUpperArm = -24f, rForearm = 26f, lThigh = 2f, rThigh = 2f))
            )
        ),

        // --- 4 FLOOR MAT ---
        MoveChoreography(
            id = "cat_cow",
            prop = StageProp.FLOOR_MAT,
            focusJoint = JointId.LUMBAR,
            cycleSec = 5f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, spine = 96f, chest = 126f, head = 142f, lUpperArm = 20f, lForearm = 20f, rUpperArm = 22f, rForearm = 20f, lThigh = -4f, lShin = -90f, rThigh = -4f, rShin = -90f), CueArrow.UP),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, spine = 128f, chest = 96f, head = 64f, lUpperArm = 26f, lForearm = 26f, rUpperArm = 28f, rForearm = 26f, lThigh = 4f, lShin = -90f, rThigh = 4f, rShin = -90f), CueArrow.DOWN),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, spine = 96f, chest = 126f, head = 142f, lUpperArm = 20f, lForearm = 20f, rUpperArm = 22f, rForearm = 20f, lThigh = -4f, lShin = -90f, rThigh = -4f, rShin = -90f))
            )
        ),
        MoveChoreography(
            id = "glute_bridge",
            prop = StageProp.FLOOR_MAT,
            focusJoint = JointId.PELVIS,
            cycleSec = 4f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, spine = -96f, chest = -96f, head = -112f, lUpperArm = 72f, lForearm = 90f, rUpperArm = 72f, rForearm = 90f, lThigh = 132f, lShin = 22f, rThigh = 130f, rShin = 20f), CueArrow.UP),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, spine = -62f, chest = -66f, head = -132f, lUpperArm = 76f, lForearm = 88f, rUpperArm = 76f, rForearm = 88f, lThigh = 100f, lShin = 4f, rThigh = 98f, rShin = 4f), CueArrow.DOWN),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, spine = -96f, chest = -96f, head = -112f, lUpperArm = 72f, lForearm = 90f, rUpperArm = 72f, rForearm = 90f, lThigh = 132f, lShin = 22f, rThigh = 130f, rShin = 20f))
            )
        ),
        MoveChoreography(
            id = "childs_pose",
            prop = StageProp.FLOOR_MAT,
            focusJoint = JointId.LUMBAR,
            cycleSec = 5f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, spine = 104f, chest = 100f, head = 94f, lUpperArm = 60f, lForearm = 78f, rUpperArm = 58f, rForearm = 78f, lThigh = 62f, lShin = -90f, rThigh = 62f, rShin = -90f), CueArrow.DOWN),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, spine = 100f, chest = 94f, head = 92f, lUpperArm = 62f, lForearm = 82f, rUpperArm = 60f, rForearm = 82f, lThigh = 62f, lShin = -90f, rThigh = 62f, rShin = -90f), CueArrow.EXPAND),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, spine = 104f, chest = 100f, head = 94f, lUpperArm = 60f, lForearm = 78f, rUpperArm = 58f, rForearm = 78f, lThigh = 62f, lShin = -90f, rThigh = 62f, rShin = -90f))
            )
        ),
        MoveChoreography(
            id = "plank_hold",
            prop = StageProp.FLOOR_MAT,
            focusJoint = JointId.LUMBAR,
            cycleSec = 4f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, Pose(facing = Facing.SIDE_RIGHT, spine = 104f, chest = 104f, head = 100f, lUpperArm = -2f, lForearm = 90f, rUpperArm = 0f, rForearm = 90f, lThigh = -76f, lShin = -76f, rThigh = -76f, rShin = -76f)),
                Keyframe(0.5f, Pose(facing = Facing.SIDE_RIGHT, spine = 106f, chest = 104f, head = 98f, lUpperArm = -4f, lForearm = 90f, rUpperArm = -2f, rForearm = 90f, lThigh = -74f, lShin = -76f, rThigh = -74f, rShin = -76f), CueArrow.EXPAND),
                Keyframe(1f, Pose(facing = Facing.SIDE_RIGHT, spine = 104f, chest = 104f, head = 100f, lUpperArm = -2f, lForearm = 90f, rUpperArm = 0f, rForearm = 90f, lThigh = -76f, lShin = -76f, rThigh = -76f, rShin = -76f))
            )
        ),

        // --- 2 EYES & BREATH ---
        MoveChoreography(
            id = "eye_20_20_20",
            prop = StageProp.EYE_TARGET,
            focusJoint = JointId.HEAD,
            cycleSec = 4f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, seatedBase().copy(head = 180f)),
                Keyframe(0.5f, seatedBase().copy(head = 180f, pelvisDy = -0.5f)),
                Keyframe(1f, seatedBase().copy(head = 180f))
            )
        ),
        MoveChoreography(
            id = "box_breathing",
            prop = StageProp.BREATH_BOX,
            focusJoint = JointId.CHEST,
            cycleSec = 16f,
            mirroredForRightSide = false,
            keyframes = listOf(
                Keyframe(0f, seatedBase().copy(lUpperArm = -16f, lForearm = -56f, rUpperArm = 16f, rForearm = 56f), CueArrow.UP),
                Keyframe(0.25f, seatedBase().copy(lUpperArm = -22f, lForearm = -48f, rUpperArm = 22f, rForearm = 48f, pelvisDy = -1.5f), CueArrow.RIGHT),
                Keyframe(0.5f, seatedBase().copy(lUpperArm = -22f, lForearm = -48f, rUpperArm = 22f, rForearm = 48f, pelvisDy = -1.5f), CueArrow.DOWN),
                Keyframe(0.75f, seatedBase().copy(lUpperArm = -16f, lForearm = -56f, rUpperArm = 16f, rForearm = 56f), CueArrow.LEFT),
                Keyframe(1f, seatedBase().copy(lUpperArm = -16f, lForearm = -56f, rUpperArm = 16f, rForearm = 56f))
            )
        )
    )

    val BY_ID: Map<String, MoveChoreography> = ALL_LIST.associateBy { it.id }

    fun get(id: String): MoveChoreography = BY_ID[id] ?: IDLE_BREATHE
}
