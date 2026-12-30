package com.movecoach.render

/**
 * Crisp 5x7 pixel bitmap font for the 180px portrait canvas.
 */
object BitmapFonts {
    private val GLYPHS: Map<Char, Array<String>> = mapOf(
        '0' to arrayOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
        '1' to arrayOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
        '2' to arrayOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
        '3' to arrayOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
        '4' to arrayOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
        '5' to arrayOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
        '6' to arrayOf("01110", "10000", "11110", "10001", "10001", "10001", "01110"),
        '7' to arrayOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
        '8' to arrayOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
        '9' to arrayOf("01110", "10001", "10001", "01111", "00001", "00001", "01110"),
        'A' to arrayOf("01110", "10001", "10001", "11111", "10001", "10001", "10001"),
        'B' to arrayOf("11110", "10001", "10001", "11110", "10001", "10001", "11110"),
        'C' to arrayOf("01110", "10001", "10000", "10000", "10000", "10001", "01110"),
        'D' to arrayOf("11100", "10010", "10001", "10001", "10001", "10010", "11100"),
        'E' to arrayOf("11111", "10000", "10000", "11110", "10000", "10000", "11111"),
        'F' to arrayOf("11111", "10000", "10000", "11110", "10000", "10000", "10000"),
        'G' to arrayOf("01110", "10001", "10000", "10111", "10001", "10001", "01110"),
        'H' to arrayOf("10001", "10001", "10001", "11111", "10001", "10001", "10001"),
        'I' to arrayOf("01110", "00100", "00100", "00100", "00100", "00100", "01110"),
        'J' to arrayOf("00111", "00010", "00010", "00010", "10010", "10010", "01100"),
        'K' to arrayOf("10001", "10010", "10100", "11000", "10100", "10010", "10001"),
        'L' to arrayOf("10000", "10000", "10000", "10000", "10000", "10000", "11111"),
        'M' to arrayOf("10001", "11011", "10101", "10101", "10001", "10001", "10001"),
        'N' to arrayOf("10001", "11001", "10101", "10011", "10001", "10001", "10001"),
        'O' to arrayOf("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
        'P' to arrayOf("11110", "10001", "10001", "11110", "10000", "10000", "10000"),
        'Q' to arrayOf("01110", "10001", "10001", "10001", "10101", "10010", "01101"),
        'R' to arrayOf("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
        'S' to arrayOf("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
        'T' to arrayOf("11111", "00100", "00100", "00100", "00100", "00100", "00100"),
        'U' to arrayOf("10001", "10001", "10001", "10001", "10001", "10001", "01110"),
        'V' to arrayOf("10001", "10001", "10001", "10001", "10001", "01010", "00100"),
        'W' to arrayOf("10001", "10001", "10001", "10101", "10101", "11011", "10001"),
        'X' to arrayOf("10001", "10001", "01010", "00100", "01010", "10001", "10001"),
        'Y' to arrayOf("10001", "10001", "01010", "00100", "00100", "00100", "00100"),
        'Z' to arrayOf("11111", "00001", "00010", "00100", "01000", "10000", "11111"),
        '-' to arrayOf("00000", "00000", "00000", "11111", "00000", "00000", "00000"),
        '+' to arrayOf("00000", "00100", "00100", "11111", "00100", "00100", "00000"),
        '.' to arrayOf("00", "00", "00", "00", "00", "11", "11"),
        ',' to arrayOf("00", "00", "00", "00", "01", "01", "10"),
        ':' to arrayOf("00", "11", "11", "00", "11", "11", "00"),
        '\'' to arrayOf("01", "01", "10", "00", "00", "00", "00"),
        '/' to arrayOf("00001", "00010", "00010", "00100", "01000", "01000", "10000"),
        '(' to arrayOf("010", "100", "100", "100", "100", "100", "010"),
        ')' to arrayOf("010", "001", "001", "001", "001", "001", "010"),
        '·' to arrayOf("00", "00", "00", "11", "11", "00", "00"),
        '×' to arrayOf("00000", "10001", "01010", "00100", "01010", "10001", "00000"),
        ' ' to arrayOf("000", "000", "000", "000", "000", "000", "000"),
        '<' to arrayOf("00010", "00100", "01000", "10000", "01000", "00100", "00010"),
        '>' to arrayOf("01000", "00100", "00010", "00001", "00010", "00100", "01000")
    )

    enum class Align { LEFT, CENTER, RIGHT }

    const val LINE_HEIGHT = 7

    fun measure(text: String, scale: Int = 1): Int {
        val s = text.uppercase()
        var w = 0
        for (i in s.indices) {
            val g = GLYPHS[s[i]] ?: GLYPHS[' ']!!
            w += g[0].length * scale
            if (i < s.lastIndex) w += scale
        }
        return w
    }

    fun drawText(
        buf: PixelBuffer,
        text: String,
        x: Int,
        y: Int,
        color: Int,
        scale: Int = 1,
        align: Align = Align.LEFT,
        outlineColor: Int = 0
    ) {
        val s = text.uppercase()
        var cx = when (align) {
            Align.LEFT -> x
            Align.CENTER -> x - measure(s, scale) / 2
            Align.RIGHT -> x - measure(s, scale)
        }
        val hasOutline = (outlineColor ushr 24) != 0
        for (ch in s) {
            val g = GLYPHS[ch] ?: GLYPHS[' ']!!
            val gw = g[0].length
            if (hasOutline) {
                for (r in g.indices) {
                    val row = g[r]
                    for (c in 0 until gw) {
                        if (row[c] == '1') {
                            buf.fillRect(cx + c * scale - 1, y + r * scale, scale + 2, scale, outlineColor)
                            buf.fillRect(cx + c * scale, y + r * scale - 1, scale, scale + 2, outlineColor)
                        }
                    }
                }
            }
            for (r in g.indices) {
                val row = g[r]
                for (c in 0 until gw) {
                    if (row[c] == '1') {
                        buf.fillRect(cx + c * scale, y + r * scale, scale, scale, color)
                    }
                }
            }
            cx += (gw + 1) * scale
        }
    }

    fun wrapLines(text: String, maxWidthPx: Int, scale: Int = 1, maxLines: Int = 2): List<String> {
        val words = text.trim().uppercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = words[0]
        for (i in 1 until words.size) {
            val candidate = "$current ${words[i]}"
            if (measure(candidate, scale) <= maxWidthPx) {
                current = candidate
            } else {
                lines.add(current)
                current = words[i]
                if (lines.size >= maxLines) break
            }
        }
        if (lines.size < maxLines) {
            lines.add(current)
        }
        return lines
    }

    fun drawWrappedText(
        buf: PixelBuffer,
        text: String,
        centerX: Int,
        topY: Int,
        maxWidthPx: Int,
        color: Int,
        lineGap: Int = 2,
        scale: Int = 1,
        maxLines: Int = 2
    ): Int {
        val lines = wrapLines(text, maxWidthPx, scale, maxLines)
        val step = LINE_HEIGHT * scale + lineGap
        for (i in lines.indices) {
            drawText(buf, lines[i], centerX, topY + i * step, color, scale, Align.CENTER)
        }
        return lines.size
    }
}
