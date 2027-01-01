package com.launchermaster.creador.core

import kotlin.math.ceil

/**
 * Cuerpo esculpido: en vez de una caja por parte, usa muchas rebanadas delgadas con las esquinas recortadas.
 * Usa los mismos huesos y la misma textura de siempre, así que la ropa, las skins y las animaciones siguen sirviendo.
 */
class Sculpt(private val m: Model, private val d: Design) {
    /** Medio ancho, medio fondo y cuánto se adelanta (-) a cierta altura */
    private class Cut(val y: Float, val w: Float, val z: Float, val push: Float = 0f)
    /** Lugar de una parte en la textura, con su capa de encima */
    private class Area(val u: Int, val v: Int, val w: Int, val h: Int, val d: Int, val overU: Int, val overV: Int)

    private val style = d.pick(Part.Body)

    fun build() {
        for (n in listOf("UpBody", "UpperBody", "Jacket", "Head")) m.bones.getValue(n).cubes.clear()
        for (s in listOf("Left", "Right")) for (n in listOf("Arm", "ForeArm", "Hand", "Sleeve", "Leg", "LowerLeg", "Foot", "Pants", "LowerPants")) m.bones.getValue(s + n).cubes.clear()
        m.bones.getValue("LeftForeSleeve").cubes.clear(); m.bones.getValue("rightForeSleeve").cubes.clear()
        torso(); head()
        for (s in listOf(1, -1)) { arm(s); leg(s) }
    }

    private fun at(cuts: List<Cut>, y: Float): Cut {
        val i = cuts.indexOfFirst { it.y >= y }
        if (i <= 0) return if (i == 0) cuts.first() else cuts.last()
        val a = cuts[i - 1]; val b = cuts[i]; val t = (y - a.y) / (b.y - a.y); val k = t * t * (3 - 2 * t)
        fun mid(p: Float, q: Float) = p + (q - p) * k
        return Cut(y, mid(a.w, b.w), mid(a.z, b.z), mid(a.push, b.push))
    }

    /** Rebana de [from] a [to]. [low] y [high] son la altura que cubre el dibujo de la textura. */
    private fun carve(bone: String, a: Area, cuts: List<Cut>, from: Float, to: Float, low: Float, high: Float, cx: Float = 0f, step: Float = 0.75f) {
        val b = m.bones.getValue(bone); val n = ceil((to - from) / step).toInt(); val dy = (to - from) / n
        val over = (a.overU != a.u || a.overV != a.v) && (0 until 2 * (a.w + a.d)).any { i -> (a.d until a.d + a.h).any { j -> m.pixels[a.overU + i, a.overV + j] ushr 24 != 0 } }
        for (i in 0 until n) {
            val y = from + i * dy; val c = at(cuts, y + dy / 2)
            val v0 = (high - y - dy) / (high - low) * a.h; val v1 = (high - y) / (high - low) * a.h
            slab(b, a.u, a.v, a, cx, y, dy, c, v0, v1, 0f)
            if (over) slab(b, a.overU, a.overV, a, cx, y, dy, c, v0, v1, 0.2f)
        }
    }

    /** Tres cajas cruzadas forman una rebanada sin esquinas */
    private fun slab(b: Bone, u: Int, v: Int, a: Area, cx: Float, y: Float, dy: Float, c: Cut, v0: Float, v1: Float, grow: Float) {
        for ((kx, kz) in listOf(1f to 0.56f, 0.87f to 0.85f, 0.58f to 1f)) {
            val hw = c.w * kx + grow; val hd = c.z * kz + grow
            val mx = (1 - kx) / 2; val mz = (1 - kz) / 2
            val row = v + a.d + v0; val tall = v1 - v0
            fun side(start: Int, size: Int, cut: Float) = floatArrayOf(start + size * cut, row, size * (1 - 2 * cut), tall)
            val front = side(u + a.d, a.w, mx)
            val lid = floatArrayOf(front[0], row + tall * 0.4f, front[2], tall * 0.2f)
            b.cubes += Cube(
                floatArrayOf(cx - hw, y, c.push - hd), floatArrayOf(hw * 2, dy, hd * 2), 0f, FloatArray(3), FloatArray(3),
                arrayOf(front, side(u, a.d, mz), side(u + 2 * a.d + a.w, a.w, mx), side(u + a.d + a.w, a.d, mz), lid, lid)
            )
        }
    }

    private fun torso() {
        val cuts = when (style) {
            3 -> listOf(Cut(12f, 3.75f, 2.05f), Cut(13.4f, 3.6f, 2f), Cut(16f, 2.7f, 1.55f), Cut(18f, 2.95f, 1.65f), Cut(21f, 3.3f, 1.75f), Cut(22.6f, 3.45f, 1.65f), Cut(23.4f, 2.9f, 1.4f), Cut(24f, 1.5f, 1.3f))
            4 -> listOf(Cut(12f, 3.55f, 1.95f), Cut(15f, 3.5f, 1.9f), Cut(18f, 4.1f, 2.15f), Cut(20.6f, 4.6f, 2.5f, -0.15f), Cut(22.4f, 4.7f, 2.3f), Cut(23.3f, 3.6f, 1.9f), Cut(24f, 2f, 1.6f))
            else -> listOf(Cut(12f, 3.5f, 1.9f), Cut(14.5f, 3.3f, 1.8f), Cut(18f, 3.6f, 1.95f), Cut(21f, 3.9f, 2.05f), Cut(22.6f, 3.95f, 1.95f), Cut(23.4f, 3.1f, 1.6f), Cut(24f, 1.6f, 1.4f))
        }
        val a = Area(16, 16, 8, 12, 4, 16, 32)
        carve("UpBody", a, cuts, 12f, 18f, 12f, 24f); carve("UpperBody", a, cuts, 18f, 24f, 12f, 24f)
        // El pecho es parte de la ropa: toma el dibujo del frente de la playera
        if (style == 3) for (s in listOf(1, -1)) for ((y, h, w, out) in listOf(floatArrayOf(18.9f, 0.6f, 1.15f, 0.45f), floatArrayOf(19.5f, 0.7f, 1.4f, 0.85f), floatArrayOf(20.2f, 0.7f, 1.4f, 0.8f), floatArrayOf(20.9f, 0.6f, 1.25f, 0.5f), floatArrayOf(21.5f, 0.5f, 1.05f, 0.22f))) chest(a, s * 1.5f, y, h, w, out)
        if (style == 4) for (s in listOf(1, -1)) chest(a, s * 1.9f, 19.4f, 2.7f, 1.75f, 0.35f, 2.35f)
    }

    private fun chest(a: Area, cx: Float, y: Float, h: Float, w: Float, out: Float, base: Float = 1.6f) {
        val b = m.bones.getValue("UpperBody")
        for (layer in 0..1) {
            val u = if (layer == 0) a.u else a.overU; val v = if (layer == 0) a.v else a.overV; val g = layer * 0.2f
            val u0 = u + a.d + (cx - w + 4f); val row = v + a.d + (24f - y - h)
            if (layer == 1 && m.pixels[(u0 + w).toInt(), row.toInt()] ushr 24 == 0) continue
            for ((kx, kz) in listOf(1f to 0.6f, 0.7f to 1f)) {
                val hw = w * kx + g / 2; val front = floatArrayOf(u0 + w * (1 - kx), row, 2 * w * kx, h); val edge = floatArrayOf(front[0], row, 0.5f, h)
                b.cubes += Cube(floatArrayOf(cx - hw, y - g / 2, -base - out * kz - g), floatArrayOf(hw * 2, h + g, out * kz + 0.3f), 0f, FloatArray(3), FloatArray(3),
                    arrayOf(front, edge, FloatArray(4), edge, floatArrayOf(front[0], row, front[2], 0.4f), floatArrayOf(front[0], row + h - 0.4f, front[2], 0.4f)))
            }
        }
    }

    private fun head() {
        // Barbilla más delgada y coronilla redonda. El frente queda plano para la cara.
        val cuts = listOf(Cut(24f, 2.7f, 3.3f, -0.7f), Cut(25f, 3.5f, 3.75f, -0.25f), Cut(26.5f, 3.95f, 4f), Cut(30f, 4f, 4f), Cut(31.3f, 3.7f, 3.75f), Cut(32f, 3f, 3.2f))
        carve("Head", Area(0, 0, 8, 8, 8, 0, 0), cuts, 24f, 32f, 24f, 32f)
    }

    private fun arm(s: Int) {
        val name = if (s > 0) "Left" else "Right"
        val a = if (s > 0) Area(32, 48, 4, 12, 4, 48, 48) else Area(40, 16, 4, 12, 4, 40, 32)
        val k = when (style) { 3 -> 0.84f; 4 -> 1.22f; else -> 1f }
        val cx = s * when (style) { 3 -> 4.55f; 4 -> 6.1f; else -> 5.35f }
        val cuts = listOf(Cut(11.5f, 0.85f * k, 1.1f * k), Cut(12.4f, 1.1f * k, 1.35f * k), Cut(13.3f, 1f * k, 1.05f * k), Cut(15.8f, 1.4f * k, 1.45f * k), Cut(17.5f, 1.25f * k, 1.3f * k), Cut(20.3f, (if (style == 4) 1.65f else 1.5f) * k, 1.6f * k), Cut(22.4f, 1.6f * k, 1.6f * k), Cut(23.5f, 0.9f * k, 1.1f * k))
        carve(name + "Arm", a, cuts, 17.5f, 23.5f, 11.5f, 23.5f, cx); carve(name + "ForeArm", a, cuts, 11.5f, 17.5f, 11.5f, 23.5f, cx)
    }

    private fun leg(s: Int) {
        val name = if (s > 0) "Left" else "Right"
        val a = if (s > 0) Area(16, 48, 4, 12, 4, 0, 48) else Area(0, 16, 4, 12, 4, 0, 32)
        val k = when (style) { 3 -> 0.94f; 4 -> 1.08f; else -> 1f }
        val cuts = listOf(Cut(0f, 1.35f * k, 2.15f * k, -0.55f), Cut(1f, 1.3f * k, 1.8f * k, -0.4f), Cut(2f, 1.05f * k, 1.2f * k), Cut(4.6f, 1.5f * k, 1.65f * k, 0.1f), Cut(6.1f, 1.4f * k, 1.5f * k), Cut(8f, 1.65f * k, 1.75f * k), Cut(11f, 1.95f * k, 2f * k), Cut(12.1f, 1.9f * k, 1.9f * k))
        carve(name + "Leg", a, cuts, 6.08f, 12.08f, 0.08f, 12.08f, s * 1.9f); carve(name + "LowerLeg", a, cuts, 0.08f, 6.08f, 0.08f, 12.08f, s * 1.9f)
    }
}
