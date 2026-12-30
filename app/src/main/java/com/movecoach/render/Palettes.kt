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

    // Dedicated RPG pixel-art shading & sel-out slots
    const val SKIN_OUTLINE = 30
    const val HAIR_HI = 31
    const val HAIR_MID = 32
    const val HAIR_DARK = 33
    const val HAIR_OUTLINE = 34
    const val EYE_IRIS = 35
    const val EYE_PUPIL = 36
    const val EYE_GLINT = 37
    const val SOCK_LIGHT = 38
    const val SHOE_SOLE = 39
    const val SLEEVE_DARK = 40
    const val SLEEVE_HI = 41

    private fun rgb(hex: Int): Int = (0xFF shl 24) or (hex and 0xFFFFFF)

    val WORKSHOP_DAY = Palette(
        id = "day",
        displayName = "Workshop",
        colors = intArrayOf(
            0x00000000,         // 0: transparent
            rgb(0x181D2B),      // 1: BG_WALL (lifted so dark far legs read clearly!)
            rgb(0x202738),      // 2: BG_SEAM
            rgb(0x242C40),      // 3: FLOOR_BASE
            rgb(0x3D4A68),      // 4: FLOOR_EDGE
            rgb(0x161B29),      // 5: CARD_BG
            rgb(0x3B4763),      // 6: BORDER
            rgb(0x0B0E14),      // 7: OUTLINE (deep charcoal ink)
            rgb(0xEEF2F8),      // 8: TEXT_PRI
            rgb(0x8D9BB5),      // 9: TEXT_DIM
            rgb(0x2E384F),      // 10: PROP_DARK
            rgb(0x4C5A78),      // 11: PROP_MID
            rgb(0x7A8BAD),      // 12: PROP_LIGHT
            rgb(0xF0C29A),      // 13: SKIN_NEAR (warm peach)
            rgb(0xC99067),      // 14: SKIN_FAR (warm shaded skin)
            rgb(0x5A7363),      // 15: TOP_NEAR (muted sage-olive jacket)
            rgb(0x384A3F),      // 16: TOP_FAR (jacket shadow)
            rgb(0x334059),      // 17: PANTS_NEAR (slate-indigo athletic joggers)
            rgb(0x222D42),      // 18: PANTS_FAR (distinct from BG_WALL!)
            rgb(0x1E232E),      // 19: SHOE (dark sneaker)
            rgb(0x64C27B),      // 20: ACCENT_MOVE
            rgb(0x224A2E),      // 21: ACCENT_MOVE_DIM
            rgb(0xFFD24A),      // 22: ACCENT_FOCUS
            rgb(0xFFAE2B),      // 23: ACCENT_ALERT
            rgb(0xE86A38),      // 24: ACCENT_STRENGTH
            rgb(0x52B2D4),      // 25: ACCENT_RESET
            rgb(0x7E9C89),      // 26: TOP_HI (jacket highlight)
            rgb(0x4E6182),      // 27: PANTS_HI (joggers highlight)
            rgb(0xFCE0C5),      // 28: SKIN_HI (skin highlight)
            rgb(0x354566),      // 29: GHOST_FILL (comic afterimage)
            rgb(0x5E3622),      // 30: SKIN_OUTLINE (warm brown sel-out)
            rgb(0xEEF3F9),      // 31: HAIR_HI (bright silver-white)
            rgb(0xB5C2D4),      // 32: HAIR_MID (silver slate)
            rgb(0x6D7B91),      // 33: HAIR_DARK (slate shadow)
            rgb(0x232A38),      // 34: HAIR_OUTLINE
            rgb(0x3DA8D9),      // 35: EYE_IRIS (crisp blue-teal)
            rgb(0x122438),      // 36: EYE_PUPIL
            rgb(0xFFFFFF),      // 37: EYE_GLINT
            rgb(0xDCE4F0),      // 38: SOCK_LIGHT (crisp sock band)
            rgb(0x8894AB),      // 39: SHOE_SOLE
            rgb(0x293342),      // 40: SLEEVE_DARK (fitted dark slate sleeve)
            rgb(0x455369)       // 41: SLEEVE_HI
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
            rgb(0xC2894E),      // SKIN_NEAR
            rgb(0x875A2D),      // SKIN_FAR
            rgb(0x7A542B),      // TOP_NEAR
            rgb(0x472F16),      // TOP_FAR
            rgb(0x302010),      // PANTS_NEAR
            rgb(0x1A1108),      // PANTS_FAR
            rgb(0x211509),      // SHOE
            rgb(0xD98B2B),
            rgb(0x42260A),
            rgb(0xFFD080),
            rgb(0xE8942E),
            rgb(0xC9591E),
            rgb(0xB87F3B),
            rgb(0xA6763E),      // TOP_HI
            rgb(0x4F351C),      // PANTS_HI
            rgb(0xE3AC6F),      // SKIN_HI
            rgb(0x2B1C0E),      // GHOST_FILL
            rgb(0x422710),      // SKIN_OUTLINE
            rgb(0xF7D7A6),      // HAIR_HI
            rgb(0xC49A60),      // HAIR_MID
            rgb(0x785932),      // HAIR_DARK
            rgb(0x291B0C),      // HAIR_OUTLINE
            rgb(0xE8A848),      // EYE_IRIS
            rgb(0x241405),      // EYE_PUPIL
            rgb(0xFFF0CC),      // EYE_GLINT
            rgb(0xCC9E62),      // SOCK_LIGHT
            rgb(0x785732),      // SHOE_SOLE
            rgb(0x24170B),      // SLEEVE_DARK
            rgb(0x422C16)       // SLEEVE_HI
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
            rgb(0xB55757),      // SKIN_NEAR
            rgb(0x7A3434),      // SKIN_FAR
            rgb(0x6E2727),      // TOP_NEAR
            rgb(0x401414),      // TOP_FAR
            rgb(0x2E1010),      // PANTS_NEAR
            rgb(0x1A0808),      // PANTS_FAR
            rgb(0x210A0A),      // SHOE
            rgb(0xD9483B),
            rgb(0x3D120F),
            rgb(0xFF9C94),
            rgb(0xE65050),
            rgb(0xC22D2D),
            rgb(0xB85656),
            rgb(0x9C3D3D),      // TOP_HI
            rgb(0x4D1B1B),      // PANTS_HI
            rgb(0xD97777),      // SKIN_HI
            rgb(0x2B0D0D),      // GHOST_FILL
            rgb(0x3B1414),      // SKIN_OUTLINE
            rgb(0xF5B5B5),      // HAIR_HI
            rgb(0xBA7272),      // HAIR_MID
            rgb(0x703C3C),      // HAIR_DARK
            rgb(0x260D0D),      // HAIR_OUTLINE
            rgb(0xF08A8A),      // EYE_IRIS
            rgb(0x240707),      // EYE_PUPIL
            rgb(0xFFD6D6),      // EYE_GLINT
            rgb(0xC77F7F),      // SOCK_LIGHT
            rgb(0x733B3B),      // SHOE_SOLE
            rgb(0x240B0B),      // SLEEVE_DARK
            rgb(0x401717)       // SLEEVE_HI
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
            rgb(0x8CF5AE),      // SKIN_NEAR
            rgb(0x4DA369),      // SKIN_FAR
            rgb(0x2E7D4A),      // TOP_NEAR
            rgb(0x184729),      // TOP_FAR
            rgb(0x133821),      // PANTS_NEAR
            rgb(0x091F12),      // PANTS_FAR
            rgb(0x0D2416),      // SHOE
            rgb(0x6AF28C),
            rgb(0x144021),
            rgb(0xD9FFE2),
            rgb(0xA2F765),
            rgb(0x47E0A0),
            rgb(0x5CE6C6),
            rgb(0x4FBA73),      // TOP_HI
            rgb(0x235937),      // PANTS_HI
            rgb(0xC7FFD9),      // SKIN_HI
            rgb(0x143822),      // GHOST_FILL
            rgb(0x154024),      // SKIN_OUTLINE
            rgb(0xE0FFEA),      // HAIR_HI
            rgb(0x90DBA8),      // HAIR_MID
            rgb(0x468A5D),      // HAIR_DARK
            rgb(0x0D2917),      // HAIR_OUTLINE
            rgb(0x6AF2E0),      // EYE_IRIS
            rgb(0x051F14),      // EYE_PUPIL
            rgb(0xFFFFFF),      // EYE_GLINT
            rgb(0xBDFAD0),      // SOCK_LIGHT
            rgb(0x4A9965),      // SHOE_SOLE
            rgb(0x0E2618),      // SLEEVE_DARK
            rgb(0x1E4A30)       // SLEEVE_HI
        )
    )

    val ALL: List<Palette> = listOf(WORKSHOP_DAY, NIGHT_AMBER, NIGHT_RED, RETRO_PHOSPHOR)

    fun byId(id: String): Palette = ALL.firstOrNull { it.id == id } ?: WORKSHOP_DAY

    fun next(current: Palette): Palette {
        val idx = ALL.indexOfFirst { it.id == current.id }
        return ALL[(idx + 1).coerceAtLeast(0) % ALL.size]
    }
}
