package com.movecoach.render

/**
 * Handcrafted high-detail 22x22 ASCII pixel-art head sprites inspired by classic
 * 32-bit RPG characters: tousled silver-slate hair, expressive blue-teal eyes with
 * white catchlights, warm peach skin shading, and crisp silhouette outlines.
 *
 * Notice the sprites omit outer black borders because [SpriteCanvas.applyMorphologicalOutline]
 * generates crisp material-aware sel-out borders around the whole assembled character!
 */
object HeadSprites {
    val LEGEND: Map<Char, Int> = mapOf(
        '.' to Palettes.TRANSPARENT,
        'H' to Palettes.HAIR_HI,
        'M' to Palettes.HAIR_MID,
        'D' to Palettes.HAIR_DARK,
        'K' to Palettes.HAIR_OUTLINE,
        'L' to Palettes.SKIN_HI,
        'S' to Palettes.SKIN_NEAR,
        'B' to Palettes.SKIN_FAR,
        'I' to Palettes.EYE_IRIS,
        'P' to Palettes.EYE_PUPIL,
        'W' to Palettes.EYE_GLINT,
        'O' to Palettes.SKIN_OUTLINE
    )

    val FRONT: List<String> = listOf(
        ".......HHMMHMMD.......",
        ".....HHHHMMHHMMDD.....",
        "....HHHHHMMMHHMMDD....",
        "...HHHHMMMMMMHMMDDD...",
        "..DHHMMHHMMMMMMHMDDD..",
        "..DHHMMHHMMMMMMDDMDD..",
        ".DDHHMHHMDHMMMDMMMDDD.",
        ".DDHMHHMDKSMMMKDMDDDD.",
        ".DDHMHMDSSSMMMDSSDDDD.",
        ".DDMMDDKSSSMMDKSSDDDD.",
        ".DDMDDBBLLSBBSSLLBDDD.",
        "..DD.BBLOOBBBBBOOB.DD.",
        ".....BBLWPSSSSPWLBB...",
        "....BSSLIPSSSSPILSBB..",
        "....BSSLIPSSSSPILSBB..",
        ".....BSBOPSSSSPOBSB...",
        ".....BBSSSSSSSSSBB....",
        "......BBSSSLSSSBB.....",
        ".......BBSSSSSBB......",
        "........BBBBBBB.......",
        ".........BBBB.........",
        "......................"
    )

    val SIDE_RIGHT: List<String> = listOf(
        "......HHMMHMMD........",
        "....HHHHMMHHMMDD......",
        "...HHHHHMMMHHMMDD.....",
        "..HHHHMMMMMMHMMDDD....",
        ".DDHHMMHHMMMMMHMMMDD..",
        ".DDHHMMHHMMMMMMHMMDDD.",
        ".DDHHMMHHMMMHHMMMDMDD.",
        ".DDHHMMMMMMMHMMMMMMDD.",
        ".DDHHMMMMMMMDKSMMMDD..",
        ".DDHHMMMMMDKSSSMMMDD..",
        ".DDHHMMMDKBSSSSLLBD...",
        ".DDHHMMDSSSSBBOOBB....",
        ".DDMMMDSSBBSSBLWPS....",
        ".DDMMDDSBBLSSSLIPS....",
        "..DDMDDSBBLSSSLIPSS...",
        "..DDMDDSBBBBSSBOPSS...",
        "...DDD.BBBBSSSSSSB....",
        "........BBBSSSSSB.....",
        ".........BBBSSBB......",
        "..........BBBBB.......",
        "...........BBB........",
        "......................"
    )

    val THREE_QUARTER: List<String> = listOf(
        "......HHMMHMMD........",
        "....HHHHMMHHMMDD......",
        "...HHHHHMMMHHMMDD.....",
        "..HHHHMMMMMMHMMDDD....",
        "..DHHMMHHMMMMMMHMDDD..",
        "..DHHMMHHMMMMMMDDMDD..",
        ".DDHHMHHMDHMMMDMMMDDD.",
        ".DDHMHHMDKSMMMKDMDDDD.",
        ".DDHMHMDSSSMMMDSSDDDD.",
        ".DDMMDDKSSSMMDKSSDDDD.",
        ".DDMDDBBLLSBBSSLLBDDD.",
        "..DD.BBLOOBBBBBOOB.DD.",
        ".....BBSLWPSSBBLWP....",
        "....BSSLIPSSSSLIPS....",
        "....BSSLIPSSSSLIPSS...",
        ".....BSBOPSSSSBOPSS...",
        ".....BBSSSSSSSSSBB....",
        "......BBSSSLSSSBB.....",
        ".......BBSSSSSBB......",
        "........BBBOBBB.......",
        ".........BBBB.........",
        "......................"
    )
}
