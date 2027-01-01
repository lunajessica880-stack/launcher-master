package com.launchermaster.creador.core

/** Dibuja la cara con cuatro puntos por cada punto normal, para que los ojos se vean finos */
class Face(private val d: Design) {
    private val skin = d.color(Part.Body)
    private val ink = shade(mix(d.color(Part.Hair), rgb(0x15171F), 0.7f), 0.8f)

    /** Pinta en los dos lados a la vez; [x] se cuenta desde el centro hacia afuera */
    private fun both(p: Pixels, x: Int, y: Int, c: Int) { p[15 - x, y] = c; p[16 + x, y] = c }

    fun open() = Pixels(32, 12).also { p ->
        val style = d.pick(Part.Eyes); val c = d.color(Part.Eyes)
        if (style == 6) return@also
        if (style == 5) { for (x in 3..11) for (y in 4..7) both(p, x, y, if (y == 4 || y == 7) shade(c, 0.6f) else mix(c, rgb(0xFFFFFF), 0.45f)); return@also }
        val top = if (style == 2) 4 else 1
        for (side in 0..1) {
            val base = if (style == 4 && side == 1) d.second(Part.Eyes) else c
            fun put(x: Int, y: Int, v: Int) { p[if (side == 0) 15 - x else 16 + x, y] = v }
            for (x in 3..10) for (y in top..10) {
                val corner = (y == 10 && (x == 3 || x == 10)) || (y == top && x == 3)
                if (corner) continue
                val iris = x in 4..8
                put(x, y, when {
                    y == top || (y == top + 1 && x > 8) -> ink
                    !iris -> rgb(0xF6F8FF)
                    y == top + 1 -> shade(base, 0.45f)
                    else -> mix(shade(base, 0.62f), mix(base, rgb(0xFFFFFF), 0.4f), (y - top - 1) / 8f)
                })
            }
            put(11, top, ink); put(11, top - 1, ink); if (style != 2) put(10, top - 1, ink)
            when (style) {
                1 -> for (y in top + 1..9) put(6, y, ink)
                3 -> { for (k in -2..2) { put(6 + k, 6, rgb(0xFFF6B0)); put(6, 6 + k, rgb(0xFFF6B0)) } }
                else -> for (x in 5..7) for (y in 5..7) put(x, y, shade(base, 0.28f))
            }
            // El brillo va del mismo lado en los dos ojos
            val shine = if (side == 0) 8 else 5
            put(shine, top + 2, rgb(0xFFFFFF)); put(shine, top + 3, rgb(0xFFFFFF)); put(if (side == 0) 7 else 4, top + 2, rgb(0xFFFFFF))
            put(if (side == 0) 4 else 7, 9, mix(base, rgb(0xFFFFFF), 0.7f))
        }
    }

    fun closed() = Pixels(32, 12).also { p ->
        if (d.pick(Part.Eyes) == 6) return@also
        for (x in 2..12) for (y in 0..11) both(p, x, y, skin)
        for (x in 3..11) both(p, x, if (x in 5..9) 9 else 8, ink)
    }

    fun rest() = Pixels(32, 20).also { p ->
        // Filas 0-3: cejas. Filas 12-19: mejillas y boca
        if (d.pick(Part.Eyes) != 6) {
            val brow = shade(d.color(Part.Hair), 0.7f)
            for (x in 4..10) both(p, x, if (d.pick(Part.Eyes) == 2) 3 - x / 5 else if (x in 6..8) 0 else 1, brow)
        }
        val line = mix(skin, rgb(0x5A1420), 0.7f); val cheek = mix(skin, d.color(Part.Cheeks), 0.6f)
        when (d.pick(Part.Cheeks)) {
            1 -> for (x in 9..13) for (y in 13..14) both(p, x, y, if ((x + y) % 2 == 0) cheek else mix(skin, cheek, 0.6f))
            2 -> for ((x, y) in listOf(8 to 13, 10 to 14, 12 to 13, 11 to 12)) both(p, x, y, shade(skin, 0.72f))
            3 -> for (k in 0..5) p[4 + k, 11 + k] = mix(skin, d.color(Part.Cheeks), 0.75f)
            4 -> for (k in 0..3) { both(p, 11 + k, 12, d.color(Part.Cheeks)); both(p, 11 + k, 14, d.color(Part.Cheeks)) }
        }
        when (d.pick(Part.Mouth)) {
            0 -> { for (x in 0..2) both(p, x, 17, line); both(p, 3, 16, line) }
            1 -> { for (x in 0..3) both(p, x, 16, line); p[18, 17] = rgb(0xFFFFFF); p[18, 18] = rgb(0xFFFFFF) }
            2 -> for (x in 0..2) both(p, x, 17, line)
            3 -> { for (x in 0..3) for (y in 15..18) if (!(x == 3 && y > 16)) both(p, x, y, if (y == 15) rgb(0xFFFFFF) else if (y == 18) rgb(0xFF7F8E) else shade(line, 0.8f)) }
            4 -> { both(p, 0, 16, line); both(p, 1, 17, line); both(p, 2, 17, line); both(p, 3, 16, line) }
        }
    }
}
