package com.launchermaster.creador.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Dibuja el modelo en una imagen, sin necesitar la tarjeta gráfica */
class Renderer(val w: Int, val h: Int) {
    val out = IntArray(w * h)
    private val depth = FloatArray(w * h)

    /** Matriz de 3x4 */
    private class Mat(val m: FloatArray) {
        operator fun times(o: Mat) = Mat(FloatArray(12).also { r ->
            for (i in 0..2) for (j in 0..3) r[i * 4 + j] = m[i * 4] * o.m[j] + m[i * 4 + 1] * o.m[4 + j] + m[i * 4 + 2] * o.m[8 + j] + if (j == 3) m[i * 4 + 3] else 0f
        })
        fun x(a: Float, b: Float, c: Float) = m[0] * a + m[1] * b + m[2] * c + m[3]
        fun y(a: Float, b: Float, c: Float) = m[4] * a + m[5] * b + m[6] * c + m[7]
        fun z(a: Float, b: Float, c: Float) = m[8] * a + m[9] * b + m[10] * c + m[11]
    }
    private fun move(x: Float, y: Float, z: Float) = Mat(floatArrayOf(1f, 0f, 0f, x, 0f, 1f, 0f, y, 0f, 0f, 1f, z))
    /** Giro con el mismo sentido que usan los modelos del juego */
    private fun turn(rx: Float, ry: Float, rz: Float): Mat {
        val k = PI.toFloat() / 180f
        val a = -rx * k; val b = ry * k; val c = -rz * k
        val ca = cos(a); val sa = sin(a); val cb = cos(b); val sb = sin(b); val cc = cos(c); val sc = sin(c)
        return Mat(floatArrayOf(cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa, 0f, sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa, 0f, -sb, cb * sa, cb * ca, 0f))
    }
    private fun around(p: FloatArray, r: Mat) = move(p[0], p[1], p[2]) * r * move(-p[0], -p[1], -p[2])

    /** [seconds] mueve colas, alas y pelo; [walk] hace caminar al modelo */
    fun draw(model: Model, yaw: Float, pitch: Float, zoom: Float = 1f, seconds: Float = 0f, walk: Boolean = false, hidden: Set<String> = emptySet()) {
        out.fill(0); depth.fill(Float.MAX_VALUE)
        val view = move(0f, 0f, 90f) * turn(-pitch, yaw, 0f) * move(0f, -17f, 0f)
        val done = HashMap<String, Mat>()
        val blink = seconds % 4f in 3.7f..3.85f
        fun world(b: Bone): Mat = done.getOrPut(b.name) {
            val up = b.parent?.let { world(model.bones.getValue(it)) } ?: view
            var x = b.rot[0]; var y = b.rot[1]; var z = b.rot[2]
            b.sway?.let { s -> val k = s.at(seconds); x += s.x * k; y += s.y * k; z += s.z * k }
            if (walk) {
                val k = sin(seconds * 5f)
                when (b.name) { "LeftArm" -> x += 32 * k; "RightArm" -> x -= 32 * k; "LeftLeg" -> x -= 34 * k; "RightLeg" -> x += 34 * k; "LeftLowerLeg" -> x += max(0f, 26 * k); "RightLowerLeg" -> x += max(0f, -26 * k); "LeftForeArm", "RightForeArm" -> x -= 12f }
            } else when (b.name) { "LeftArm" -> z -= 4f; "RightArm" -> z += 4f }
            val m = up * around(b.pivot, turn(x, y, z))
            if (b.name == "Parpadeo" && blink) m * move(0f, 0f, -1f) else m
        }
        val scale = min(w / 34f, h / 46f) * 90f * zoom
        for (b in model.bones.values) { if (b.cubes.isEmpty() || b.name in hidden) continue; val m = world(b); for (c in b.cubes) cube(model.pixels, if (c.rot.all { it == 0f }) m else m * around(c.pivot, turn(c.rot[0], c.rot[1], c.rot[2])), c, scale) }
    }

    private fun cube(t: Pixels, m: Mat, c: Cube, scale: Float) {
        val x0 = c.origin[0] - c.inflate; val y0 = c.origin[1] - c.inflate; val z0 = c.origin[2] - c.inflate
        val x1 = c.origin[0] + c.size[0] + c.inflate; val y1 = c.origin[1] + c.size[1] + c.inflate; val z1 = c.origin[2] + c.size[2] + c.inflate
        // Esquinas: arriba-izquierda, arriba-derecha y abajo-izquierda de cada dibujo
        quad(t, m, c.uv[NORTH], x0, y1, z0, x1, y1, z0, x0, y0, z0, scale)
        quad(t, m, c.uv[EAST], x0, y1, z1, x0, y1, z0, x0, y0, z1, scale)
        quad(t, m, c.uv[SOUTH], x1, y1, z1, x0, y1, z1, x1, y0, z1, scale)
        quad(t, m, c.uv[WEST], x1, y1, z0, x1, y1, z1, x1, y0, z0, scale)
        quad(t, m, c.uv[UP], x0, y1, z1, x1, y1, z1, x0, y1, z0, scale)
        quad(t, m, c.uv[DOWN], x0, y0, z0, x1, y0, z0, x0, y0, z1, scale)
    }

    private fun quad(t: Pixels, m: Mat, uv: FloatArray, ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, cx: Float, cy: Float, cz: Float, scale: Float) {
        if (uv[2] == 0f || uv[3] == 0f) return
        val px = m.x(ax, ay, az); val py = m.y(ax, ay, az); val pz = m.z(ax, ay, az)
        val ux = m.x(bx, by, bz) - px; val uy = m.y(bx, by, bz) - py; val uz = m.z(bx, by, bz) - pz
        val vx = m.x(cx, cy, cz) - px; val vy = m.y(cx, cy, cz) - py; val vz = m.z(cx, cy, cz) - pz
        // n apunta hacia afuera; si no mira hacia la cámara no se dibuja
        var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx
        val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz); if (len < 1e-6f) return
        nx /= len; ny /= len; nz /= len
        if (nx * px + ny * py + nz * pz >= 0f) return
        val bright = (0.7f + 0.32f * max(0f, ny) + 0.26f * max(0f, -nz) - 0.12f * max(0f, nx)).coerceIn(0.45f, 1.12f)
        val sx = FloatArray(4); val sy = FloatArray(4)
        for (i in 0..3) { val a = if (i == 1 || i == 2) 1f else 0f; val b = if (i >= 2) 1f else 0f; val z = pz + a * uz + b * vz; if (z < 1f) return; sx[i] = w / 2f + (px + a * ux + b * vx) / z * scale; sy[i] = h / 2f - (py + a * uy + b * vy) / z * scale }
        val minX = max(0, sx.min().toInt()); val maxX = min(w - 1, sx.max().toInt() + 1); val minY = max(0, sy.min().toInt()); val maxY = min(h - 1, sy.max().toInt() + 1)
        // Se lanza un rayo por punto y se busca dónde toca la cara
        val d0 = nx * px + ny * py + nz * pz
        val uu = ux * ux + uy * uy + uz * uz; val vv = vx * vx + vy * vy + vz * vz
        for (y in minY..maxY) for (x in minX..maxX) {
            val rx = (x + 0.5f - w / 2f) / scale; val ry = -(y + 0.5f - h / 2f) / scale
            val den = nx * rx + ny * ry + nz; if (abs(den) < 1e-7f) continue
            val z = d0 / den; val at = y * w + x
            if (z < 1f || z >= depth[at] - 0.002f) continue
            val qx = rx * z - px; val qy = ry * z - py; val qz = z - pz
            val a = (qx * ux + qy * uy + qz * uz) / uu; val b = (qx * vx + qy * vy + qz * vz) / vv
            if (a < 0f || a >= 1f || b < 0f || b >= 1f) continue
            val tx = kotlin.math.floor(uv[0] + a * uv[2]).toInt().coerceIn(0, t.w - 1); val ty = kotlin.math.floor(uv[1] + b * uv[3] - if (uv[3] < 0) 0.001f else 0f).toInt().coerceIn(0, t.h - 1)
            val c = t[tx, ty]; if (c ushr 24 < 128) continue
            depth[at] = z; out[at] = shade(c or (0xFF shl 24), bright)
        }
    }
}
