package com.movecoach.render

/**
 * Handcrafted 28x28 ASCII pixel-art head sprites inspired by classic 32-bit RPGs.
 *
 * Designed to stamp at exact **1:1 art-pixels** onto [SpriteCanvas] (`~80` art-px tall
 * character, exact integer upscale `2x..6x` with zero mixels and zero procedural polygon
 * artifacts). Side profile uses a subtle classic 1-px nose bump (no pointy beak!).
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
        "..........HHMMHHMD..........",
        ".......HHHHHMMHHMMMDD.......",
        ".....HHHHHHHMMMMHMMMMDD.....",
        "....HHHHHHMMMMMMMMHMMDDD....",
        "...HHHHHMMMMHHMMMMHMMDDDD...",
        "..DHHHMHHHHHMMMMMMHHMMDDDD..",
        "..DHHMMHHHHMMMMMMMMHMMDDDD..",
        ".DDHHMMHHHMMHMMMDMMHMMDDDDD.",
        ".DDHHMHHHMMDHMMMDMHHMMDDDDD.",
        ".DDHMHHHMMDMKMMMKDMMMDMDDDD.",
        ".DDHMHHMDMMDKMMMKDMMMDMDDDD.",
        ".DDMMDDKSSSMMMMMMSSSSKDDDDD.",
        ".DDMMDDKSSSMMMMDMSSSSKDDDDD.",
        ".DDMDDBBLLSBBSSBBSSLLBDDDDD.",
        "..DD.BBLOOOBBBBBBOOOBB.DDD..",
        "..D..BBLWWPSSSSSSWWPBB..D...",
        "....BBSSIIPSSSSSSIIPSSBB....",
        "....BBSSIIPSSSSSSIIPSSBB....",
        "....BBSSIIPSSSSSSIIPSSBB....",
        ".....BSBOPOSSSSSSOPOBSB.....",
        ".....BBBSSSSSSSSSSSSBBB.....",
        "......BBSSSSSLSSSSSSBB......",
        ".......BBSSSSSSSSSSBB.......",
        "........BBBSSBBSSBBB........",
        ".........BBBBBBBBBB.........",
        "..........BBBBBBBB..........",
        "...........BBBBBB...........",
        "............................"
    )

    val SIDE_RIGHT: List<String> = listOf(
        ".........HHMMHHMD...........",
        "......HHHHHMMHHMMMDD........",
        "....HHHHHHHMMMMHMMMMDD......",
        "...HHHHHHMMMMMMMMHMMDDD.....",
        "..HHHHHMMMMHHMMMMHMMDDDD....",
        ".DDHHHMHHHHHMMMMMMHHMMDDD...",
        ".DDHHMMHHHHMMMMMMMMHMMDDDD..",
        ".DDHHMMHHHMMHMMMDMMHMMDDDD..",
        ".DDHHMHHHMMDHMMMDMHHMMDDDD..",
        ".DDHHMHHHMMMDMMMMMMMHMDDDD..",
        ".DDHHMMHHHHMDKMMMMMMHMDDD...",
        ".DDHHMMHHMMDKSSSMMMMMMDDD...",
        ".DDHHMMHMMDKSSSSSMMMMDDD....",
        ".DDHHMMMDSSSSBBBSSLLBD......",
        ".DDHHMMDSSSBBSSBBBOOBB......",
        ".DDMMMDSSBBBLSSSBLWPSS......",
        ".DDMMDDSBBLSSSSSSLIPSS......",
        "..DDMDDSBBLSSSSSSLIPSSS.....",
        "..DDMDDSBBBBSSSSSBOPSS......",
        "...DDD.BBBBSSSSSSBBSS.......",
        "........BBBBSSSSSSSS........",
        ".........BBBSSSSSSBB........",
        "..........BBBSSSSBB.........",
        "...........BBBSSBB..........",
        "............BBBBB...........",
        ".............BBB............",
        "............................",
        "............................"
    )

    val THREE_QUARTER: List<String> = listOf(
        ".........HHMMHHMD...........",
        "......HHHHHMMHHMMMDD........",
        "....HHHHHHHMMMMHMMMMDD......",
        "...HHHHHHMMMMMMMMHMMDDD.....",
        "..HHHHHMMMMHHMMMMHMMDDDD....",
        "..DHHHMHHHHHMMMMMMHHMMDDDD..",
        "..DHHMMHHHHMMMMMMMMHMMDDDD..",
        ".DDHHMMHHHMMHMMMDMMHMMDDDDD.",
        ".DDHHMHHHMMDHMMMDMHHMMDDDDD.",
        ".DDHMHHHMMDMKMMMKDMMMDMDDDD.",
        ".DDHMHHMDMMDKMMMKDMMMDMDDDD.",
        ".DDMMDDKSSSMMMMMMSSSSKDDDDD.",
        ".DDMMDDKSSSMMMMDMSSSSKDDDDD.",
        ".DDMDDBBLLSBBSSBBSSLLBDDDDD.",
        "..DD.BBLOOOBBBBBBOOOBB.DDD..",
        ".....BBSSLWPSSSSSWWPBB......",
        "....BBSSIIPSSSSSSIIPSSB.....",
        "....BBSSIIPSSSSSSIIPSSBB....",
        "....BBSSIIPSSSSSSIIPSSBB....",
        ".....BSBOPOSSSSSSOPOBSB.....",
        ".....BBBSSSSSSSSSSSSBBB.....",
        "......BBSSSSSLSSSSSSBB......",
        ".......BBSSSSSSSSSSBB.......",
        "........BBBSSBBSSBBB........",
        ".........BBBBBBBBBB.........",
        "..........BBBBBBBB..........",
        "...........BBBBBB...........",
        "............................"
    )
}
