package com.launchermaster.creador.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Pone las piezas en 3D: pelo, orejas, colas, alas, gorros y ropa con volumen */
class Parts(private val m: Model, private val d: Design) {
    private fun rot(x: Float = 0f, y: Float = 0f, z: Float = 0f) = floatArrayOf(x, y, z)
    private fun plain(c: Int): Paint = { f, i, j, w, h -> shade(c, (if (f == DOWN) 0.8f else 1.03f - 0.12f * j / h) * (0.97f + noise(i, j, f) * 0.06f)) }
    private fun metal(c: Int): Paint = { f, i, j, w, h -> shade(c, if (i == 0 || j == 0) 1.22f else if (i == w - 1 || j == h - 1) 0.78f else 1f) }
    private fun glow(c: Int): Paint = { _, i, j, _, _ -> mix(c, rgb(0xFFFFFF), 0.35f + 0.25f * noise(i, j)) }
    /** Mechones: columnas claras y oscuras, un brillo arriba y las puntas con el segundo color */
    private fun hair(from: Float = 0f, to: Float = 0.3f, ring: Boolean = false): Paint {
        val a = d.color(Part.Hair); val b = d.second(Part.Hair)
        return { f, i, j, _, h ->
            val t = if (f == UP) from else if (f == DOWN) to else from + (to - from) * (j + 0.5f) / h
            val c = mix(a, b, (t - 0.45f) * 2f)
            val strand = 0.9f + 0.16f * noise(i, 0, f) + if (ring && f < 4 && j in 1..2) 0.08f else 0f
            shade(c, strand)
        }
    }
    private fun fur(c: Int): Paint = { f, i, j, _, _ -> shade(c, 0.92f + 0.14f * noise(i, j, f)) }
    private fun fade(a: Int, b: Int, back: Boolean = false): Paint = { f, i, j, w, h ->
        val t = if (back) (if (f == EAST) 1f - (i + .5f) / w else if (f == WEST) (i + .5f) / w else if (f == UP || f == DOWN) 1f - (j + .5f) / h else if (f == SOUTH) 1f else 0f) else (j + .5f) / h
        shade(mix(a, b, t), 0.93f + 0.12f * noise(i, j, f))
    }
    private fun side(s: Int, x: Float, w: Float) = if (s > 0) x else -(x + w)
    private fun tag(s: Int) = if (s > 0) "Izq" else "Der"

    fun build() { face(); hairdo(); ears(); head(); clothes(); tail(); wings(); extra() }

    private fun face() {
        val art = Face(d)
        val b = m.bone("CaraFina", "Head", 0f, 24f, 0f)
        m.plate(b, -4f, 24f, -4.03f, 8f, 5f, art.rest())
        if (d.pick(Part.Eyes) == 6) return
        m.plate(b, -4f, 25.2f, -4.05f, 8f, 3f, art.open())
        // Los ojos cerrados esperan dentro de la cabeza y salen al parpadear
        m.plate(m.bone("Parpadeo", "Head", 0f, 24f, 0f), -4f, 25.2f, -3.09f, 8f, 3f, art.closed())
    }

    private fun cap(h: Bone, back: Float, sides: Float) {
        m.box(h, -4.5f, 31.2f, -4.4f, 9f, 1.5f, 9f, hair())
        m.box(h, -4.5f, back, 3.3f, 9f, 31.3f - back, 1.4f, hair(0f, if (back < 22f) 1f else 0.4f, true))
        for (s in listOf(1, -1)) {
            m.box(h, side(s, 3.7f, 1f), sides, -1.6f, 1f, 31.3f - sides, 5.2f, hair(0f, if (sides < 24f) 0.8f else 0.4f, true))
            m.box(h, side(s, 3.75f, 0.9f), sides + 0.6f, -4.5f, 0.9f, 30.8f - sides, 3f, hair(0f, 0.6f, true), rot(z = 0f))
        }
    }

    private fun fringe(h: Bone, lengths: List<Float>, lean: Float = 0f) {
        val w = 9f / lengths.size
        lengths.forEachIndexed { i, len ->
            val x = -4.5f + i * w
            m.box(h, x, 31.4f - len, -4.95f - (i % 2) * 0.15f, w + 0.15f, len, 0.95f, hair(0f, 0.5f, true), rot(z = lean * (i - lengths.size / 2f)), floatArrayOf(x + w / 2, 31.4f, -4.5f))
        }
    }

    private fun strand(name: String, x: Float, y: Float, z: Float, parts: List<FloatArray>, rz: Float, rx: Float, phase: Float, parent: String = "Head") {
        var from = parent; var top = y
        parts.forEachIndexed { i, p ->
            val b = m.bone("$name${i + 1}", from, x, top, z, if (i == 0) rx else -rx * 0.35f, 0f, if (i == 0) rz else -rz * 0.3f, Sway(3f + i, 0f, 2f + i, 1, phase - i * 0.12f))
            m.box(b, x - p[0] / 2, top - p[1], z - p[2] / 2, p[0], p[1] + 0.3f, p[2], hair(i.toFloat() / parts.size, (i + 1f) / parts.size))
            from = b.name; top -= p[1]
        }
    }

    private fun hairdo() {
        val style = d.pick(Part.Hair); if (style == 0) return
        val h = m.bone("Pelo", "Head", 0f, 24f, 0f)
        when (style) {
            1 -> { cap(h, 25f, 27f); fringe(h, listOf(3f, 4f, 2.6f, 3.6f, 2.8f), 5f); for ((x, z, a) in listOf(Triple(-3f, -1f, 25f), Triple(-.5f, -2f, 5f), Triple(1.5f, 1f, -20f))) m.box(h, x, 32.2f, z, 2.4f, 1.6f, 2.4f, hair(), rot(-12f, 0f, a)) }
            2 -> { cap(h, 21.5f, 22.5f); fringe(h, listOf(4.4f, 3.2f, 2.6f, 3f, 3.4f, 4.6f), 3f) }
            3 -> { cap(h, 22f, 21f); fringe(h, listOf(4.2f, 3.2f, 3.4f, 2.8f, 3.2f, 4.2f), 2f); strand("PeloLargo", 0f, 23f, 4f, listOf(floatArrayOf(8.6f, 5f, 1.5f), floatArrayOf(7.4f, 5f, 1.3f), floatArrayOf(5.6f, 3f, 1.1f)), 0f, 7f, 0f) }
            4 -> { cap(h, 25f, 25.5f); fringe(h, listOf(4.6f, 2.8f, 3.4f, 2.6f, 4.6f), 4f); m.box(h, -1.4f, 30f, 4.2f, 2.8f, 2.6f, 1.6f, plain(shade(d.second(Part.Hair), 0.8f))); strand("Coleta", 0f, 31.5f, 6.2f, listOf(floatArrayOf(3.6f, 5f, 3f), floatArrayOf(3.2f, 5f, 2.6f), floatArrayOf(2f, 4f, 1.8f)), 0f, 30f, 0f) }
            5 -> { cap(h, 25f, 25.5f); fringe(h, listOf(4.6f, 3.2f, 2.6f, 3.2f, 4.6f), 4f); for (s in listOf(1, -1)) { m.box(h, side(s, 4.3f, 1.3f), 28.6f, -0.6f, 1.3f, 2.2f, 2.2f, plain(shade(d.second(Part.Hair), 0.8f))); strand("Coleta${tag(s)}", s * 6.2f, 30.4f, 0.5f, listOf(floatArrayOf(2.6f, 5f, 2.8f), floatArrayOf(2.8f, 5f, 2.8f), floatArrayOf(1.6f, 4f, 1.6f)), -s * 16f, 0f, if (s > 0) 0f else 0.15f) } }
            6 -> { cap(h, 25f, 26.5f); fringe(h, listOf(3.6f, 4.6f, 2.8f, 4f, 3.4f), 9f); for ((k, p) in listOf(floatArrayOf(0f, 32f, -3f, 0f, -22f), floatArrayOf(-3.4f, 31f, -1f, 38f, 0f), floatArrayOf(3.4f, 31f, -1f, -38f, 0f), floatArrayOf(-2f, 32f, 1f, 20f, -10f), floatArrayOf(2f, 32f, 1.5f, -20f, -10f), floatArrayOf(-3f, 28f, 3.6f, 30f, 45f), floatArrayOf(3f, 28f, 3.6f, -30f, 45f), floatArrayOf(0f, 30.5f, 3.6f, 0f, 35f)).withIndex()) { val b = m.bone("Punta$k", "Pelo", p[0], p[1], p[2], -p[4], 0f, -p[3]); m.box(b, p[0] - 1.5f, p[1] - 1f, p[2] - 1.5f, 3f, 3.4f, 3f, hair(0f, 0.5f)); m.box(b, p[0] - 0.8f, p[1] + 2.4f, p[2] - 0.8f, 1.6f, 2f, 1.6f, hair(1f, 1f)) } }
            7 -> { m.box(h, -5.6f, 26.5f, -3.2f, 11.2f, 7.4f, 8.8f, hair(0f, 0.3f)); m.box(h, -4.6f, 33.4f, -2.6f, 9.2f, 1.4f, 7.4f, hair()); m.box(h, -4.8f, 24.5f, 0.6f, 9.6f, 3f, 5.6f, hair(0.4f, 0.8f)); for ((i, x) in listOf(-5.2f, -3f, -0.9f, 1.2f, 3.1f).withIndex()) m.box(h, x, 29.2f + (i % 2) * 0.6f, -5.3f, 2.3f, 3.4f, 2.6f, hair(0f, 0.6f), rot(z = (i - 2) * 6f)) }
            8 -> { for (i in 0..5) { val b = m.bone("Cresta$i", "Pelo", 0f, 30f, -3f + i * 1.6f, if (i < 5) 26f - i * 14f else -70f); m.box(b, -1.1f, 30f, -3.9f + i * 1.6f, 2.2f, 5.4f - abs(i - 2) * 0.5f, 1.9f, { f, x, y, w, hh -> hair(0f, 1f)(f, x, hh - 1 - y, w, hh) }) } }
            9 -> { cap(h, 25f, 26f); fringe(h, listOf(4f, 3f, 2.6f, 3f, 4f), 3f); for (s in listOf(1, -1)) { m.box(h, side(s, 2.2f, 3.4f), 31.6f, -1f, 3.4f, 3.4f, 3.4f, hair(0f, 0.6f, true), rot(z = -s * 15f)); m.box(h, side(s, 2.4f, 2.6f), 31.4f, -0.6f, 2.6f, 0.8f, 2.6f, plain(shade(d.second(Part.Hair), 0.8f))) } }
            10 -> {
                cap(h, 24f, 25.5f); fringe(h, listOf(4.8f, 3.6f, 3f, 2.6f, 4.4f), 5f)
                strand("Trenza", 0f, 25.5f, 4.8f, List(5) { floatArrayOf(if (it % 2 == 0) 2.8f else 2.2f, if (it == 4) 1.6f else 2.4f, 1.9f) }, 0f, 9f, 0f)
            }
        }
    }

    private fun ears() {
        val c = d.color(Part.Ears); val s2 = d.second(Part.Ears); val inner = mix(s2, rgb(0xFFC2CE), 0.5f)
        val style = d.pick(Part.Ears); if (style == 0) return
        for (s in listOf(1, -1)) {
            val twitch = Sway(0f, 0f, s * 2.5f, 1, if (s > 0) 0f else 0.1f)
            fun ear(x: Float, y: Float, z: Float, rx: Float, ry: Float, rz: Float) = m.bone("Oreja${tag(s)}", "Head", s * x, y, z, rx, s * ry, s * rz, twitch)
            when (style) {
                1, 2 -> {
                    val k = if (style == 1) 1.25f else 1.6f
                    val b = ear(2.9f, 31.8f, -0.5f, 0f, -12f, -10f)
                    for ((i, w) in listOf(4.2f, 3f, 1.6f).withIndex()) {
                        val col = if (style == 2 && i == 2) s2 else c
                        m.box(b, side(s, 2.9f - w / 2 + i * 0.25f, w), 31.4f + i * 1.3f * k, -1f, w, 1.4f * k, 1.4f, fur(col))
                    }
                    m.box(b, side(s, 1.9f, 2.2f), 32.4f, -1.25f, 2.2f, 1.7f * k, 0.3f, plain(inner))
                }
                3 -> {
                    val b = ear(2f, 32f, 0f, 6f, 0f, -9f)
                    m.box(b, side(s, 0.7f, 2.6f), 31.6f, -0.7f, 2.6f, 5.4f, 1.4f, fur(c)); m.box(b, side(s, 1.3f, 1.4f), 32.4f, -0.95f, 1.4f, 4.4f, 0.3f, plain(inner))
                    val t = m.bone("Oreja${tag(s)}Punta", b.name, s * 2f, 37f, 0f, if (s > 0) 0f else -34f, 0f, 0f, Sway(4f, 0f, 0f, 1, 0.2f))
                    m.box(t, side(s, 0.9f, 2.2f), 36.6f, -0.65f, 2.2f, 3.4f, 1.3f, fur(c)); m.box(t, side(s, 1.4f, 1.2f), 36.8f, -0.9f, 1.2f, 2.2f, 0.3f, plain(inner))
                }
                4 -> { val b = ear(3.4f, 32f, 0f, 0f, 0f, -24f); m.box(b, side(s, 1.5f, 4f), 31.8f, -0.9f, 4f, 3.2f, 1.7f, fur(c)); m.box(b, side(s, 2.2f, 2.6f), 34.8f, -0.85f, 2.6f, 0.8f, 1.6f, fur(c)); m.box(b, side(s, 2.4f, 2.2f), 32.6f, -1.1f, 2.2f, 1.8f, 0.3f, plain(inner)) }
                5 -> { val b = ear(4.6f, 32f, -0.5f, 0f, 0f, -20f); m.box(b, side(s, 4.6f, 1.3f), 27.2f, -2.4f, 1.3f, 5f, 3.8f, fur(c)); m.box(b, side(s, 4.7f, 1.1f), 25.8f, -1.9f, 1.1f, 1.6f, 2.8f, fur(s2)) }
                6 -> { val b = ear(4f, 27.6f, 0f, 0f, -28f, 14f); val k = plain(d.color(Part.Body)); m.box(b, side(s, 3.8f, 1.6f), 26.7f, -0.6f, 1.6f, 1.9f, 0.9f, k); m.box(b, side(s, 5.2f, 1.5f), 27.2f, -0.5f, 1.5f, 1.4f, 0.7f, k); m.box(b, side(s, 6.5f, 1.3f), 27.7f, -0.4f, 1.3f, 0.8f, 0.5f, k) }
            }
        }
    }

    private fun head() {
        val c = d.color(Part.Head); val s2 = d.second(Part.Head)
        val style = d.pick(Part.Head); if (style == 0) return
        val h = m.bone("Adorno", "Head", 0f, 24f, 0f)
        when (style) {
            1 -> for (s in listOf(1, -1)) {
                val a = m.bone("Cuerno${tag(s)}1", "Head", s * 3f, 31.5f, -1f, -14f, 0f, s * 34f); m.box(a, side(s, 2f, 2f), 31.3f, -2f, 2f, 3.6f, 2f, fade(c, shade(c, 0.8f)))
                val b = m.bone("Cuerno${tag(s)}2", a.name, s * 3f, 34.6f, -1f, -22f, 0f, -s * 22f); m.box(b, side(s, 2.25f, 1.5f), 34.4f, -1.75f, 1.5f, 3.4f, 1.5f, fade(mix(c, s2, 0.5f), c))
                val t = m.bone("Cuerno${tag(s)}3", b.name, s * 3f, 37.6f, -1f, 8f, 0f, -s * 20f); m.box(t, side(s, 2.55f, 0.9f), 37.4f, -1.45f, 0.9f, 2.8f, 0.9f, plain(s2))
            }
            2 -> for (s in listOf(1, -1)) { val a = m.bone("Cuerno${tag(s)}1", "Head", s * 2.6f, 31.8f, -2.5f, 10f, 0f, s * 18f); m.box(a, side(s, 1.8f, 1.6f), 31.4f, -3.3f, 1.6f, 2.4f, 1.6f, plain(c)); m.box(a, side(s, 2.15f, 0.9f), 33.7f, -2.95f, 0.9f, 1.8f, 0.9f, plain(s2)) }
            3 -> { val a = m.bone("Cuerno", "Head", 0f, 30.8f, -4f, 28f); for (i in 0..3) m.box(a, -0.9f + i * 0.2f, 30.6f + i * 1.4f, -4.9f + i * 0.2f, 1.8f - i * 0.4f, 1.5f, 1.8f - i * 0.4f, glow(if (i % 2 == 0) c else s2)) }
            4 -> {
                m.box(h, -4.7f, 32.2f, -4.7f, 9.4f, 1.5f, 1f, metal(c)); m.box(h, -4.7f, 32.2f, 3.9f, 9.4f, 1.5f, 1f, metal(c))
                for (s in listOf(1, -1)) m.box(h, side(s, 3.7f, 1f), 32.2f, -3.8f, 1f, 1.5f, 7.8f, metal(c))
                for (x in listOf(-4.7f, -0.8f, 3.1f)) for (z in listOf(-4.75f, 3.95f)) m.box(h, x, 33.6f, z, 1.6f, if (x == -0.8f) 2f else 1.3f, 1f, metal(c))
                m.box(h, -0.6f, 32.5f, -5f, 1.2f, 1.2f, 0.4f, glow(s2))
            }
            5 -> {
                val a = m.bone("Aureola", "Head", 0f, 36f, 0f, 0f, 0f, 0f, Sway(3f, 0f, 3f, 1, 0.3f))
                m.box(a, -3f, 35.6f, -4f, 6f, 0.9f, 1.1f, glow(c)); m.box(a, -3f, 35.6f, 2.9f, 6f, 0.9f, 1.1f, glow(c))
                for (s in listOf(1, -1)) m.box(a, side(s, 2.9f, 1.1f), 35.6f, -3f, 1.1f, 0.9f, 6f, glow(c))
            }
            6 -> {
                m.box(h, -7f, 31.8f, -7f, 14f, 0.8f, 14f, plain(c)); m.box(h, -4.7f, 32.4f, -4.7f, 9.4f, 1.6f, 9.4f, plain(s2)); m.box(h, -4.2f, 33.8f, -4.2f, 8.4f, 2.4f, 8.4f, plain(c))
                val a = m.bone("SombreroPunta", "Adorno", 0f, 36f, 0f, -12f, 0f, 6f, Sway(2f, 0f, 2f, 1, 0.1f)); m.box(a, -2.9f, 35.8f, -2.9f, 5.8f, 3f, 5.8f, plain(c))
                val b = m.bone("SombreroPunta2", a.name, 0f, 38.6f, 0f, -26f, 0f, 8f); m.box(b, -1.7f, 38.4f, -1.7f, 3.4f, 3f, 3.4f, plain(c)); m.box(b, -0.8f, 41.2f, -0.8f, 1.6f, 1.6f, 1.6f, glow(s2))
            }
            7 -> { m.box(h, -4.9f, 30.2f, -4.9f, 9.8f, 3.2f, 9.9f, plain(c)); m.box(h, -4.4f, 30f, -8.4f, 8.8f, 0.8f, 3.8f, plain(s2)); m.box(h, -1f, 33.2f, -1f, 2f, 0.6f, 2f, plain(s2)); m.box(h, -1.4f, 31.3f, -5.1f, 2.8f, 1.4f, 0.3f, plain(s2)) }
            8 -> { m.box(h, -5.4f, 32.4f, -0.9f, 10.8f, 1.2f, 1.8f, plain(c)); for (s in listOf(1, -1)) { m.box(h, side(s, 4.6f, 0.9f), 28.6f, -0.7f, 0.9f, 4f, 1.4f, plain(c)); m.box(h, side(s, 4.4f, 1.7f), 25.8f, -1.9f, 1.7f, 3.8f, 3.8f, plain(c)); m.box(h, side(s, 6f, 0.4f), 26.6f, -1.1f, 0.4f, 2.2f, 2.2f, glow(s2)) } }
            9 -> { for (s in listOf(1, -1)) { m.box(h, side(s, 0.5f, 4.4f), 32.4f, -3.2f, 4.4f, 3.8f, 1.8f, plain(c), rot(z = -s * 14f)); val b = m.bone("Liston${tag(s)}", "Adorno", s * 0.6f, 32.4f, -1.8f, -14f, 0f, -s * 24f, Sway(3f, 0f, 2f, 1, 0.2f)); m.box(b, side(s, 0.1f, 1.4f), 29.6f, -1.7f, 1.4f, 3f, 0.4f, plain(shade(c, 0.85f))) }; m.box(h, -1f, 33f, -3.5f, 2f, 2f, 2.3f, plain(s2)) }
        }
    }

    private fun skirt(c: Int, trim: Int, bottom: Float, wide: Float, parent: String = "UpBody") {
        val tiers = if (bottom < 5f) 4 else 2
        val step = (12.4f - bottom) / tiers
        for (i in 0 until tiers) {
            val g = 0.35f + wide * (i + 1) / tiers; val last = i == tiers - 1
            val b = m.bone("Falda${i + 1}", if (i == 0) parent else "Falda$i", 0f, 12.4f - i * step, 0f, 0f, 0f, 0f, Sway(1.2f, 0f, 1.2f, 1, -0.1f * i))
            m.box(b, -4f - g, 12.4f - (i + 1) * step, -2f - g, 8f + 2 * g, step + 0.2f, 4f + 2 * g, { f, x, y, _, h -> if (last && y == h - 1 && f < 4) trim else shade(c, (if (x % 3 == 0) 0.8f else 1f) * (1.05f - 0.1f * i / tiers)) })
        }
    }

    private fun clothes() {
        val c = d.color(Part.Top); val s2 = d.second(Part.Top); val aw = if (d.pick(Part.Body) in 1..3) 3f else 4f
        val upper = m.bone("RopaTorso", "UpperBody", 0f, 24f, 0f)
        when (d.pick(Part.Top)) {
            1 -> { m.box(upper, -3.8f, 21.8f, 1.8f, 7.6f, 3f, 2.6f, plain(shade(c, 0.92f)), rot(-14f)); for (s in listOf(1, -1)) m.box(upper, side(s, 3f, 1.4f), 22.8f, -2.5f, 1.4f, 1.6f, 4.8f, plain(shade(c, 0.95f))) }
            2 -> for (s in listOf(1, -1)) m.box(upper, side(s, 1.2f, 2.9f), 23f, -2.7f, 2.9f, 1.5f, 5.2f, plain(shade(c, 0.88f)), rot(z = s * 10f))
            3 -> for (s in listOf(1, -1)) {
                val b = m.bone("Hombrera${tag(s)}", if (s > 0) "LeftArm" else "RightArm", s * 5f, 22f, 0f)
                m.box(b, side(s, 3.7f, aw + 1f), 21.2f, -2.8f, aw + 1f, 3.1f, 5.6f, metal(c)); m.box(b, side(s, 4.1f, aw + 0.9f), 19.8f, -2.6f, aw + 0.9f, 1.5f, 5.2f, metal(s2))
                m.box(b, side(s, 3.7f + aw / 2, 1f), 24.2f, -0.5f, 1f, 1.6f, 1f, metal(s2))
            }
            4 -> { for (s in listOf(1, -1)) { val b = m.bone("Manga${tag(s)}", if (s > 0) "LeftForeArm" else "RightForeArm", s * 6f, 17.5f, 0f, 0f, 0f, 0f, Sway(2f, 0f, 0f, 1, 0.1f)); m.box(b, side(s, 3.7f, aw + 0.6f), 13.2f, -2.3f, aw + 0.6f, 4.6f, 6f, { f, _, y, _, h -> if (f < 4 && y == h - 1) s2 else shade(c, 0.97f) }) }
                m.box(m.bone("Obi", "UpBody", 0f, 15f, 0f), -2.2f, 14.6f, 2.1f, 4.4f, 3.2f, 1.6f, plain(shade(s2, 0.92f))) }
            5 -> m.box(upper, -0.7f, 22.4f, -2.7f, 1.4f, 1.2f, 0.6f, plain(shade(c, 1.1f)))
        }
        val lc = d.color(Part.Legs); val ls = d.second(Part.Legs)
        when {
            d.pick(Part.Top) == 7 -> skirt(c, s2, 3f, 1.5f)
            d.pick(Part.Legs) == 2 -> skirt(lc, ls, 7.2f, 1.7f)
            d.pick(Part.Legs) == 4 -> skirt(lc, ls, 2.4f, 2f)
            d.pick(Part.Legs) == 5 -> for (s in listOf(1, -1)) { val b = m.bone("Rodilla${tag(s)}", if (s > 0) "LeftLowerLeg" else "RightLowerLeg", s * 2f, 6f, 0f); m.box(b, side(s, 0.6f, 2.8f), 4.8f, -2.9f, 2.8f, 2.4f, 1f, metal(ls)) }
        }
    }

    private fun tail() {
        val c = d.color(Part.Tail); val s2 = d.second(Part.Tail)
        fun chain(id: String, y: Float, parts: List<FloatArray>, first: Float, bend: Float, yaw: Float, amp: Float, phase: Float, paint: (Int) -> Paint) {
            var from = "UpBody"; var z = 1.6f
            parts.forEachIndexed { i, p ->
                val b = m.bone("Cola$id${i + 1}", from, 0f, y, z, if (i == 0) first else bend, if (i == 0) yaw else 0f, 0f, Sway(amp * 0.3f, amp + i * 1.5f, 0f, 1, phase - i * 0.1f))
                m.box(b, -p[0] / 2, y - p[1] / 2, z, p[0], p[1], p[2] + 0.4f, paint(i)); from = b.name; z += p[2]
            }
        }
        val bushy = listOf(floatArrayOf(2f, 2f, 2.5f), floatArrayOf(3.4f, 3.4f, 3f), floatArrayOf(4.4f, 4.4f, 4f), floatArrayOf(3.2f, 3.2f, 3f), floatArrayOf(1.8f, 1.8f, 2f))
        fun tip(i: Int) = when { i >= 3 -> fur(s2); i == 2 -> fade(c, mix(c, s2, 0.6f), true); else -> fur(c) }
        when (d.pick(Part.Tail)) {
            1 -> chain("", 12.8f, List(6) { floatArrayOf(1.4f, 1.4f, if (it == 5) 1.8f else 2.4f) }, -35f, 21f, 0f, 9f, 0f) { if (it == 5) fur(s2) else fur(if (it % 2 == 1) shade(c, 0.86f) else c) }
            2 -> chain("", 13f, bushy, -12f, 16f, 0f, 8f, 0f, ::tip)
            3 -> chain("", 13f, listOf(floatArrayOf(2f, 2f, 2.4f), floatArrayOf(3f, 3f, 3f), floatArrayOf(3.2f, 3.2f, 3.4f), floatArrayOf(2f, 2f, 2f)), -38f, 12f, 0f, 9f, 0f) { if (it == 3) fur(s2) else fur(c) }
            4 -> { val b = m.bone("Cola1", "UpBody", 0f, 13.4f, 2f, 0f, 0f, 0f, Sway(0f, 6f, 0f, 2)); m.box(b, -1.7f, 11.8f, 1.7f, 3.4f, 3.2f, 2.8f, fur(c)); m.box(b, -1.2f, 12.3f, 4.3f, 2.4f, 2.2f, 0.8f, fur(s2)) }
            5 -> {
                val sizes = listOf(3.6f, 3f, 2.5f, 2f, 1.4f)
                chain("", 13f, sizes.map { floatArrayOf(it, it, 3.2f) }, -40f, 15f, 0f, 6f, 0f) { i -> { f, x, y, w, h -> if (f == DOWN) s2 else shade(c, if ((x + y) % 2 == 0) 1.08f else 0.9f) } }
                sizes.forEachIndexed { i, s -> val b = m.bones.getValue("Cola${i + 1}"); m.box(b, -0.4f, 13f + s / 2 - 0.1f, 2.4f + i * 3.2f, 0.8f, 1.3f, 1.4f, plain(s2)) }
            }
            6 -> for (k in 0..8) { val a = (k - 4) * 21f; val up = 34f - abs(k - 4) * 9f; chain("$k", 13f, listOf(floatArrayOf(1.2f, 1.2f, 3f), floatArrayOf(2.2f, 2.2f, 4f), floatArrayOf(1.4f, 1.4f, 3f)), up * 0.9f, 8f, a, 5f, k * 0.11f) { if (it == 2) fur(s2) else fur(c) } }
        }
    }

    private fun wings() {
        val c = d.color(Part.Wings); val s2 = d.second(Part.Wings)
        val style = d.pick(Part.Wings); if (style == 0) return
        for (s in listOf(1, -1)) {
            val a = m.bone("Ala${tag(s)}", "UpperBody", s * 1.2f, 21f, 2.2f, 0f, -s * 24f, 0f, Sway(0f, s * 11f, 0f, if (style == 3) 4 else 2))
            val k = if (style == 4) 1.25f else 1.35f
            fun up(v: Float) = 21f + (v - 21f) * k
            fun wing(b: Bone, x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, paint: Paint, rot: FloatArray = rot(), pivot: FloatArray? = null) =
                m.box(b, x * k, up(y), z, w * k, h * k, d, paint, rot, pivot?.let { floatArrayOf(it[0] * k, up(it[1]), it[2]) } ?: FloatArray(3))
            when (style) {
                1 -> {
                    wing(a, side(s, 1f, 9f), 21.6f, 2f, 9f, 1.8f, 1.2f, plain(c), rot(z = -s * 22f), floatArrayOf(s * 1f, 22f, 2.5f))
                    for (i in 0..5) { val x = 1.4f + i * 1.75f; val len = 6.5f + i * 0.9f - (if (i == 5) 1.5f else 0f); wing(a, side(s, x, 2f), 22.6f + i * 0.72f - len, 2.2f + (i % 2) * 0.25f, 2f, len, 0.7f, fade(c, mix(c, s2, 0.8f)), rot(z = s * (3f + i * 5f)), floatArrayOf(s * (x + 1f), 22.6f + i * 0.72f, 2.5f)) }
                }
                2, 4 -> {
                    val big = if (style == 4) 1.25f else 1f; val bone = shade(c, 0.7f)
                    wing(a, side(s, 0.8f, 7f * big), 21.6f, 2f, 7f * big, 1.1f, 1.1f, plain(bone), rot(z = -s * 32f), floatArrayOf(s * 0.8f, 22f, 2.5f))
                    val t = m.bone("Ala${tag(s)}2", a.name, s * 6.6f * big * k, up(21.8f + 3.6f * big), 2.5f, 0f, -s * 10f, 0f, Sway(0f, s * 7f, 0f, 2, -0.1f)); val ty = 21.8f + 3.6f * big
                    wing(t, side(s, 6.2f * big, 7f * big), ty - 0.5f, 2.05f, 7f * big, 1f, 1f, plain(bone), rot(z = s * 18f), floatArrayOf(s * 6.6f * big, ty, 2.5f))
                    if (style == 4) wing(t, side(s, 6.2f * big, 1f), ty, 2.05f, 1f, 2f, 1f, plain(s2))
                    for (i in 0..3) { val x = 1.2f + i * 1.45f * big; wing(a, side(s, x, 1.6f * big), 14.5f + i * 0.5f, 2.3f, 1.6f * big, 7.6f + i * 0.45f * big, 0.4f, membrane(s2, bone, i % 2 == 0)) }
                    for (i in 0..3) { val x = 6.6f * big + i * 1.5f * big; wing(t, side(s, x, 1.6f * big), 16.4f + i * 1.3f, 2.3f, 1.6f * big, ty - 16.4f - i * 1.3f - i * 0.45f, 0.4f, membrane(s2, bone, i % 2 == 0)) }
                }
                3 -> {
                    fun fairy(x: Float, y: Float, w: Float, h: Float, rz: Float) = wing(a, side(s, x, w), y, 2.3f, w, h, 0.4f, { _, i, j, iw, ih -> if (i == 0 || j == 0 || i == iw - 1 || j == ih - 1) c else if ((i * 2 + j) % 5 == 0) rgb(0xFFFFFF) else mix(c, s2, j.toFloat() / ih) }, rot(z = -s * rz), floatArrayOf(s * 1f, 21f, 2.5f))
                    fairy(1f, 21f, 9f, 4.5f, 38f); fairy(2f, 22.4f, 9f, 3f, 48f); fairy(1f, 16.5f, 6.5f, 3.6f, -22f)
                }
            }
        }
    }
    private fun membrane(c: Int, edge: Int, rib: Boolean): Paint = { _, i, j, _, h -> if (rib && i == 0) edge else shade(c, 1.05f - 0.25f * j / h) }

    private fun extra() {
        val c = d.color(Part.Extra); val s2 = d.second(Part.Extra)
        when (d.pick(Part.Extra)) {
            1 -> {
                val up = m.bone("CapaHombros", "UpperBody", 0f, 24f, 0f); m.box(up, -4.6f, 22.9f, -2.6f, 9.2f, 1.5f, 5.4f, plain(shade(c, 0.85f))); m.box(up, -0.8f, 22.6f, -3f, 1.6f, 1.6f, 0.6f, metal(s2))
                var from = "UpperBody"; var y = 23.6f
                for (i in 0..2) { val b = m.bone("Capa${i + 1}", from, 0f, y, 2.7f, if (i == 0) 9f else 3f, 0f, 0f, Sway(3f + i, 0f, 0f, 1, -i * 0.12f)); val w = 8.6f + i * 0.8f; m.box(b, -w / 2, y - 6.6f, 2.5f, w, 6.9f, 0.7f, { f, x, j, ww, h -> if (i == 2 && j == h - 1 || x == 0 || x == ww - 1) s2 else if (f == NORTH) shade(s2, 0.6f) else shade(c, if (x % 3 == 0) 0.88f else 1f) }); from = b.name; y -= 6.6f }
            }
            2 -> {
                val up = m.bone("Bufanda", "UpperBody", 0f, 24f, 0f); val stripe: Paint = { _, x, _, _, _ -> if (x % 4 == 0) s2 else c }; m.box(up, -4.4f, 22.7f, -3.2f, 8.8f, 2.2f, 6.4f, stripe)
                for ((i, x) in listOf(1.2f, -3.2f).withIndex()) { val b = m.bone("BufandaPunta$i", "Bufanda", x + 1f, 23.4f, 3f, 16f + i * 8f, 0f, if (i == 0) -8f else 10f, Sway(6f, 0f, 4f, 1, i * 0.2f)); m.box(b, x, 15.5f + i * 2f, 2.7f, 2f, 8f - i * 2f, 0.8f, { _, _, y, _, h -> if (y == h - 1 || y == h - 3) s2 else c }) }
            }
            3 -> { val b = m.bone("Mochila", "UpperBody", 0f, 24f, 0f); m.box(b, -3.4f, 14.6f, 2.3f, 6.8f, 8.4f, 3.2f, plain(c)); m.box(b, -3.6f, 20f, 2.2f, 7.2f, 3.4f, 3.6f, plain(shade(c, 0.85f))); m.box(b, -2.4f, 15.2f, 5.3f, 4.8f, 3.6f, 1.2f, plain(mix(c, s2, 0.25f))); m.box(b, -0.7f, 19.6f, 5.6f, 1.4f, 1.6f, 0.5f, metal(s2)); for (s in listOf(1, -1)) m.box(b, side(s, 2.1f, 1.1f), 15f, -2.5f, 1.1f, 9.3f, 0.6f, plain(shade(c, 0.7f))) }
            4 -> { val b = m.bone("Espada", "UpperBody", 0f, 18f, 3.2f, 0f, 0f, 38f); m.box(b, -0.9f, 7.5f, 2.9f, 1.8f, 14f, 0.7f, { _, x, _, w, _ -> if (x == 0) rgb(0xEAF2FF) else rgb(0xAAB6CC) }); m.box(b, -2.6f, 21.4f, 2.5f, 5.2f, 1.2f, 1.5f, metal(s2)); m.box(b, -0.6f, 22.5f, 2.7f, 1.2f, 3.6f, 1.1f, plain(c)); m.box(b, -0.9f, 26f, 2.4f, 1.8f, 1.6f, 1.7f, glow(s2)) }
            5 -> { val b = m.bone("Lazo", "UpBody", 0f, 14f, 2f); m.box(b, -1f, 13f, 2.2f, 2f, 2.2f, 1.6f, plain(s2)); for (s in listOf(1, -1)) { m.box(b, side(s, 0.8f, 4.6f), 12.8f, 2.3f, 4.6f, 3.6f, 1.2f, plain(c), rot(z = -s * 16f)); val t = m.bone("LazoPunta${tag(s)}", "Lazo", s * 0.8f, 13.2f, 2.8f, 12f, 0f, -s * 14f, Sway(5f, 0f, 3f, 1, 0.1f)); m.box(t, side(s, 0.2f, 2f), 6.4f, 2.5f, 2f, 7f, 0.6f, plain(shade(c, 0.9f))) } }
        }
    }
}

object Builder {
    fun base(name: String): String = Builder::class.java.getResourceAsStream("/base/$name")!!.use { it.readBytes().decodeToString() }
    fun kind(d: Design) = if (d.pick(Part.Body) == 1) "delgado" else "normal"

    /** [skin] es una piel propia de 64x64; si se da, reemplaza lo pintado y se conservan las piezas en 3D */
    fun build(d: Design, skin: IntArray? = null): Model {
        val m = Model(Pixels(TEX, TEX_H)); m.readBase(base("${kind(d)}.txt"))
        if (skin == null) Painter(m.pixels, d).paint() else for (y in 0 until 64) for (x in 0 until 64) m.pixels[x, y] = skin[y * 64 + x]
        if (d.pick(Part.Body) >= 2) Sculpt(m, d).build()
        Parts(m, d).build()
        return m
    }
}
