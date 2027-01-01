package com.launchermaster.creador.core

import kotlin.math.abs

/** Pinta la piel de 64x64: cuerpo, ropa pegada y zapatos */
class Painter(private val px: Pixels, private val d: Design) {
    private class Box(val u: Int, val v: Int, val w: Int, val h: Int, val d: Int) {
        fun face(f: Int) = when (f) {
            NORTH -> intArrayOf(u + d, v + d, w, h)
            EAST -> intArrayOf(u, v + d, d, h)
            SOUTH -> intArrayOf(u + 2 * d + w, v + d, w, h)
            WEST -> intArrayOf(u + d + w, v + d, d, h)
            UP -> intArrayOf(u + d, v, w, d)
            else -> intArrayOf(u + d + w, v, w, d)
        }
    }

    private val aw = if (d.pick(Part.Body) == 1) 3 else 4
    private val head = Box(0, 0, 8, 8, 8)
    private val body = Box(16, 16, 8, 12, 4)
    private val jacket = Box(16, 32, 8, 12, 4)
    private val arms = listOf(Box(40, 16, aw, 12, 4), Box(32, 48, aw, 12, 4))
    private val sleeves = listOf(Box(40, 32, aw, 12, 4), Box(48, 48, aw, 12, 4))
    private val legs = listOf(Box(0, 16, 4, 12, 4), Box(16, 48, 4, 12, 4))
    private val pants = listOf(Box(0, 32, 4, 12, 4), Box(0, 48, 4, 12, 4))
    private val skin = d.color(Part.Body)

    private fun paint(b: Box, from: Int, to: Int, color: Paint) {
        for (f in 0..5) {
            if (f == UP && from > 0 || f == DOWN && to < b.h) continue
            val r = b.face(f)
            for (j in 0 until r[3]) {
                if (f < 4 && j !in from until to) continue
                for (i in 0 until r[2]) {
                    val c = color(f, i, j, r[2], r[3])
                    if (c ushr 24 != 0) px[r[0] + i, r[1] + j] = shade(c, 0.97f + noise(r[0] + i, r[1] + j) * 0.06f)
                }
            }
        }
    }

    private fun flat(c: Int): Paint = { _, _, _, _, _ -> c }
    /** Tela: más oscura en las orillas y abajo */
    private fun cloth(c: Int): Paint = { f, i, j, w, h ->
        val edge = if (f < 4 && (i == 0 || i == w - 1)) 0.92f else 1f
        shade(c, edge * (1.04f - 0.12f * j / h))
    }
    private fun metal(c: Int): Paint = { f, i, j, w, h -> shade(c, if (f < 4 && (i + j) % 5 == 0) 1.2f else if (j == h - 1 || i == w - 1) 0.75f else 1f) }

    fun paint() {
        paint(head, 0, 8, flat(skin)); paint(head, 7, 8) { f, _, _, _, _ -> if (f < 4) shade(skin, 0.94f) else skin }
        paint(body, 0, 12, flat(skin)); (arms + legs).forEach { paint(it, 0, 12, flat(skin)) }
        shoes(); bottom(); top()
        if (d.pick(Part.Hair) != 0) scalp()
    }

    private fun scalp() {
        val c = d.color(Part.Hair)
        paint(head, 0, 8) { f, i, j, _, _ ->
            when (f) {
                UP, SOUTH -> shade(c, if (i % 2 == 0) 0.95f else 1.03f)
                NORTH -> if (j < 1) c else 0
                EAST -> if (j < 3 || (i < 5 && j < 6)) shade(c, 0.95f) else 0
                WEST -> if (j < 3 || (i > 2 && j < 6)) shade(c, 0.95f) else 0
                else -> 0
            }
        }
    }

    private fun shoes() {
        val c = d.color(Part.Shoes); val s = d.second(Part.Shoes)
        when (d.pick(Part.Shoes)) {
            0 -> { legs.forEach { paint(it, 9, 12) { f, i, j, _, _ -> if (j == 11 && f < 4) shade(s, 0.9f) else if (f == NORTH && j == 9 && i in 1..2) s else c } } }
            1 -> { legs.forEach { paint(it, 5, 12, flat(c)) }; pants.forEach { paint(it, 6, 12) { f, _, j, _, _ -> if (j == 6 && f < 4) s else if (j == 11 && f < 4) shade(c, 0.6f) else cloth(c)(f, 1, j, 4, 12) } } }
            2 -> legs.forEach { paint(it, 10, 12) { f, i, j, _, _ -> if (f >= 4 || j == 11) shade(c, 0.8f) else if (f == NORTH && i in 1..2) s else 0 } }
        }
    }

    private fun bottom() {
        val c = d.color(Part.Legs); val s = d.second(Part.Legs)
        val hem = when (d.pick(Part.Shoes)) { 1 -> 6; else -> 10 }
        val belt: Paint = { f, i, _, _, _ -> if (f == NORTH && i in 3..4) s else shade(c, 0.6f) }
        paint(body, 10, 12) { f, i, j, w, h -> if (f < 4) c else skin }
        when (d.pick(Part.Legs)) {
            0 -> { legs.forEach { paint(it, 0, hem, cloth(c)) }; paint(body, 10, 11, belt) }
            1 -> { legs.forEach { paint(it, 0, 4, cloth(c)) }; pants.forEach { paint(it, 0, 5) { f, i, j, _, h -> if (f >= 4) 0 else if (j == 4) s else cloth(c)(f, i, j, 4, h) } } }
            2, 4 -> legs.forEach { paint(it, 0, 3, flat(shade(c, 0.6f))) }
            3 -> {
                legs.forEachIndexed { n, l -> paint(l, 0, hem) { f, i, j, w, h ->
                    if (f == NORTH && ((j == 5 && i in 1..2) || (j == 7 && i == 1 + n) || (j == 2 && i == 2 - n))) 0 else if (f == NORTH && j in 4..8 && i in 1..2) shade(c, 1.25f) else cloth(c)(f, i, j, w, h)
                } }
                paint(body, 10, 11, belt)
            }
            5 -> { legs.forEach { paint(it, 0, hem, metal(shade(c, 0.8f))) }; pants.forEach { paint(it, 0, 8) { f, i, j, w, h -> if (f >= 4) 0 else if (j == 4 || j == 7) s else metal(c)(f, i, j, w, h) } } }
        }
    }

    private fun top() {
        val c = d.color(Part.Top); val s = d.second(Part.Top)
        fun sleeve(to: Int, over: Boolean = false, cuff: Int? = null, color: Int = c) = (if (over) sleeves else arms).forEach {
            paint(it, 0, to) { f, i, j, w, h -> if (cuff != null && j == to - 1 && f < 4) cuff else cloth(color)(f, i, j, w, h) }
        }
        val neck = { f: Int, i: Int, j: Int -> f == NORTH && ((j == 0 && i in 2..5) || (j == 1 && i in 3..4)) }
        when (d.pick(Part.Top)) {
            0 -> { paint(body, 0, 10) { f, i, j, w, h -> if (neck(f, i, j)) 0 else if (f == NORTH && j in 4..6 && abs(i * 2 - 7) < 9 - (j - 4) * 3 && i in 2..5) s else cloth(c)(f, i, j, w, h) }; sleeve(4, cuff = s) }
            1 -> {
                paint(body, 0, 11, cloth(c)); sleeve(12, cuff = shade(c, 0.75f))
                paint(jacket, 0, 11) { f, i, j, w, h ->
                    if (f == UP) 0 else if (j == 10) shade(c, 0.7f) else if (f == NORTH && (i == 2 || i == 5) && j in 1..4) s
                    else if (f == NORTH && j in 6..8 && i in 1..6) shade(c, if (j == 6) 0.7f else 0.86f) else cloth(c)(f, i, j, w, h)
                }
                sleeve(11, over = true, cuff = shade(c, 0.7f))
            }
            2 -> {
                paint(body, 0, 10) { f, i, j, w, h -> if (neck(f, i, j)) 0 else cloth(s)(f, i, j, w, h) }
                paint(jacket, 0, 11) { f, i, j, w, h -> if (f == UP || f == NORTH && i in 2..5) 0 else if (f == NORTH && (i == 1 || i == 6)) shade(c, 1.25f) else if (j == 10) shade(c, 0.7f) else cloth(c)(f, i, j, w, h) }
                sleeve(12); sleeve(11, over = true, cuff = s)
            }
            3 -> {
                paint(body, 0, 11, metal(shade(c, 0.7f))); sleeve(12, color = shade(c, 0.55f))
                paint(jacket, 0, 11) { f, i, j, w, h -> if (f == UP) 0 else if (f == NORTH && (j == 0 || j == 9 || i in 3..4 && j in 3..5)) s else metal(c)(f, i, j, w, h) }
                sleeves.forEach { paint(it, 7, 11) { f, i, j, w, h -> if (f < 4 && j == 7) s else metal(c)(f, i, j, w, h) } }
            }
            4 -> {
                // El cuello cruzado baja en diagonal
                paint(body, 0, 12) { f, i, j, w, h -> if (f == NORTH && (i == j + 1 || i == 6 - j)) s else if (f == NORTH && i in j + 2..5 - j) 0 else cloth(c)(f, i, j, w, h) }
                paint(jacket, 7, 10) { f, i, j, _, _ -> if (f >= 4) 0 else shade(s, if (j == 8) 0.8f else 1f) }
                sleeve(9)
            }
            5 -> {
                paint(body, 0, 11) { f, i, j, w, h -> if (f == NORTH && i in 3..4 && j in 1..7) c else if (f == NORTH && j == 0) shade(s, 0.9f) else cloth(s)(f, i, j, w, h) }
                paint(jacket, 1, 11) { f, i, j, w, h -> if (f >= 4 || f == NORTH && i in 2..5 && j < 7 - abs(i * 2 - 7)) 0 else if (f == NORTH && i == 4 && j % 2 == 0) shade(s, 0.9f) else cloth(shade(c, 0.7f))(f, i, j, w, h) }
                sleeve(11, cuff = shade(c, 0.7f), color = s)
            }
            6 -> paint(body, 1, 10) { f, i, j, w, h -> if ((f == NORTH || f == SOUTH) && j < 3 && i !in 1..2 && i !in 5..6) 0 else if (j == 9) s else cloth(c)(f, i, j, w, h) }
            7 -> {
                paint(body, 0, 12) { f, i, j, w, h -> if (f == NORTH && i in 3..4) s else cloth(c)(f, i, j, w, h) }
                paint(jacket, 0, 12) { f, i, j, w, h -> if (f == UP || f == NORTH && i in 3..4) 0 else if (j == 9) s else if (f == NORTH && (i == 2 || i == 5)) shade(s, 0.85f) else cloth(c)(f, i, j, w, h) }
                sleeve(12)
            }
        }
    }
}
