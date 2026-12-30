package com.movecoach.render

data class Palette(
    val id: String,
    val displayName: String,
    val colors: IntArray
) {
    fun colorAt(index: Int): Int = if (index in colors.indices) colors[index] else 0
}

object Palettes {
    const val TRANSPARENT = 0
    const val BG_WALL = 1
    const val BG_SEAM = 2
    const val FLOOR_BASE = 3
    const val FLOOR_EDGE = 4
    const val CARD_BG = 5
    const val BORDER = 6
    const val OUTLINE = 7
    const val TEXT_PRI = 8
    const val TEXT_DIM = 9
    const val PROP_DARK = 10
    const val PROP_MID = 11
    const val PROP_LIGHT = 12
    const val SKIN_NEAR = 13
    const val SKIN_FAR = 14
    const val TOP_NEAR = 15
    const val TOP_FAR = 16
    const val PANTS_NEAR = 17
    const val PANTS_FAR = 18
    const val SHOE = 19
    const val ACCENT_MOVE = 20
    const val ACCENT_MOVE_DIM = 21
    const val ACCENT_FOCUS = 22
    const val ACCENT_ALERT = 23
    const val ACCENT_STRENGTH = 24
    const val ACCENT_RESET = 25
    const val TOP_HI = 26
    const val PANTS_HI = 27
    const val SKIN_HI = 28
    const val GHOST_FILL = 29

    private fun rgb(hex: Int): Int = (0xFF shl 24) or (hex and 0xFFFFFF)

    val WORKSHOP_DAY = Palette(
        id = "day",
        displayName = "Workshop",
        colors = intArrayOf(
            0x00000000,         // 0: transparent
            rgb(0x111520),      // 1: BG_WALL
            rgb(0x181E2E),      // 2: BG_SEAM
            rgb(0x1D2332),      // 3: FLOOR_BASE
            rgb(0x313A52),      // 4: FLOOR_EDGE
            rgb(0x141926),      // 5: CARD_BG
            rgb(0x3A4560),      // 6: BORDER
            rgb(0x07090E),      // 7: OUTLINE (deep comic ink)
            rgb(0xEAEFF7),      // 8: TEXT_PRI
            rgb(0x8896B0),      // 9: TEXT_DIM
            rgb(0x283044),      // 10: PROP_DARK
            rgb(0x46526E),      // 11: PROP_MID
            rgb(0x7080A2),      // 12: PROP_LIGHT
            rgb(0xF1C29B),      // 13: SKIN_NEAR
            rgb(0xB98C69),      // 14: SKIN_FAR
            rgb(0xE87A24),      // 15: TOP_NEAR (warm workshop orange)
            rgb(0x9E4E14),      // 16: TOP_FAR
            rgb(0x38506E),      // 17: PANTS_NEAR
            rgb(0x243449),      // 18: PANTS_FAR
            rgb(0x40332E),      // 19: SHOE
            rgb(0x64C27B),      // 20: ACCENT_MOVE (sage green)
            rgb(0x224A2E),      // 21: ACCENT_MOVE_DIM
            rgb(0xFFD24A),      // 22: ACCENT_FOCUS (bright amber focus)
            rgb(0xFFAE2B),      // 23: ACCENT_ALERT
            rgb(0xE86A38),      // 24: ACCENT_STRENGTH
            rgb(0x52B2D4),      // 25: ACCENT_RESET (calm teal)
            rgb(0xFFAA52),      // 26: TOP_HI (cel highlight)
            rgb(0x587AA4),      // 27: PANTS_HI (cel highlight)
            rgb(0xFFDFC4),      // 28: SKIN_HI (rim highlight)
            rgb(0x2C3752)       // 29: GHOST_FILL (comic afterimage)
        )
    )

    val NIGHT_AMBER = Palette(
        id = "night_amber",
        displayName = "Amber",
        colors = intArrayOf(
            0x00000000,
            rgb(0x000000),      // Pure OLED black
            rgb(0x0D0804),
            rgb(0x140C05),
            rgb(0x2E1D0E),
            rgb(0x080502),
            rgb(0x472D14),
            rgb(0x030201),
            rgb(0xF2BA66),
            rgb(0x8C6232),
            rgb(0x1F1308),
            rgb(0x38230E),
            rgb(0x5E3C1A),
            rgb(0xB37E49),
            rgb(0x754F2C),
            rgb(0xC96F1C),
            rgb(0x7A3F0D),
            rgb(0x593618),
            rgb(0x331E0C),
            rgb(0x2E1B0C),
            rgb(0xD98B2B),
            rgb(0x42260A),
            rgb(0xFFD080),
            rgb(0xE8942E),
            rgb(0xC9591E),
            rgb(0xB87F3B),
            rgb(0xF09B43),      // 26: TOP_HI
            rgb(0x825024),      // 27: PANTS_HI
            rgb(0xD69F67),      // 28: SKIN_HI
            rgb(0x2B1C0E)       // 29: GHOST_FILL
        )
    )

    val NIGHT_RED = Palette(
        id = "night_red",
        displayName = "Red",
        colors = intArrayOf(
            0x00000000,
            rgb(0x000000),      // Pure OLED black
            rgb(0x0D0303),
            rgb(0x140505),
            rgb(0x300D0D),
            rgb(0x080202),
            rgb(0x4A1414),
            rgb(0x030101),
            rgb(0xF07A7A),
            rgb(0x8C3A3A),
            rgb(0x1F0808),
            rgb(0x381010),
            rgb(0x611D1D),
            rgb(0xA64B4B),
            rgb(0x6B2E2E),
            rgb(0xC23030),
            rgb(0x701919),
            rgb(0x4D1717),
            rgb(0x2B0C0C),
            rgb(0x260A0A),
            rgb(0xD9483B),
            rgb(0x3D120F),
            rgb(0xFF9C94),
            rgb(0xE65050),
            rgb(0xC22D2D),
            rgb(0xB85656),
            rgb(0xE85A5A),      // 26: TOP_HI
            rgb(0x732828),      // 27: PANTS_HI
            rgb(0xCC6C6C),      // 28: SKIN_HI
            rgb(0x2B0D0D)       // 29: GHOST_FILL
        )
    )

    val RETRO_PHOSPHOR = Palette(
        id = "phosphor",
        displayName = "Phosphor",
        colors = intArrayOf(
            0x00000000,
            rgb(0x030805),
            rgb(0x07140C),
            rgb(0x0A1C11),
            rgb(0x1B4A2C),
            rgb(0x050E08),
            rgb(0x25663C),
            rgb(0x020503),
            rgb(0xBDFAD0),
            rgb(0x5CA876),
            rgb(0x0E2417),
            rgb(0x1A4229),
            rgb(0x2F7548),
            rgb(0x8CF5AE),
            rgb(0x4DA369),
            rgb(0x42D16F),
            rgb(0x21703B),
            rgb(0x1E5E35),
            rgb(0x11361E),
            rgb(0x102B19),
            rgb(0x6AF28C),
            rgb(0x144021),
            rgb(0xD9FFE2),
            rgb(0xA2F765),
            rgb(0x47E0A0),
            rgb(0x5CE6C6),
            rgb(0x8AF5AA),      // 26: TOP_HI
            rgb(0x368F56),      // 27: PANTS_HI
            rgb(0xC2FFD6),      // 28: SKIN_HI
            rgb(0x143822)       // 29: GHOST_FILL
        )
    )

    val ALL: List<Palette> = listOf(WORKSHOP_DAY, NIGHT_AMBER, NIGHT_RED, RETRO_PHOSPHOR)

    fun byId(id: String): Palette = ALL.firstOrNull { it.id == id } ?: WORKSHOP_DAY

    fun next(current: Palette): Palette {
        val idx = ALL.indexOfFirst { it.id == current.id }
        return ALL[(idx + 1).coerceAtLeast(0) % ALL.size]
    }
}
