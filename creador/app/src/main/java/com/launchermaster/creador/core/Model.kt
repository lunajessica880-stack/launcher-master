package com.launchermaster.creador.core

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

const val TEX = 128
/** Alto de la textura: la piel ocupa la esquina de arriba y las piezas el resto */
const val TEX_H = 256

/** Orden de las caras: frente, derecha del personaje, espalda, izquierda, arriba, abajo */
const val NORTH = 0
const val EAST = 1
const val SOUTH = 2
const val WEST = 3
const val UP = 4
const val DOWN = 5

class Cube(
    val origin: FloatArray, val size: FloatArray, val inflate: Float,
    val pivot: FloatArray, val rot: FloatArray, val uv: Array<FloatArray>
)

/** Vaivén suave: [turns] vueltas completas cada 4 segundos, para que el ciclo cierre sin saltos */
class Sway(val x: Float, val y: Float, val z: Float, val turns: Int = 1, val phase: Float = 0f) {
    fun at(seconds: Float) = sin((seconds / 4f * turns + phase) * 2f * PI.toFloat())
}

class Bone(val name: String, val parent: String?, val pivot: FloatArray, val rot: FloatArray, val sway: Sway? = null) {
    val cubes = ArrayList<Cube>()
}

fun rgb(hex: Int) = hex or (0xFF shl 24)
fun shade(c: Int, f: Float): Int {
    fun ch(s: Int) = ((c shr s and 255) * f).roundToInt().coerceIn(0, 255) shl s
    return (c and (0xFF shl 24)) or ch(16) or ch(8) or ch(0)
}
fun mix(a: Int, b: Int, t: Float): Int {
    val k = t.coerceIn(0f, 1f)
    fun ch(s: Int) = ((a shr s and 255) * (1 - k) + (b shr s and 255) * k).roundToInt().coerceIn(0, 255) shl s
    return (0xFF shl 24) or ch(16) or ch(8) or ch(0)
}
fun light(c: Int) = ((c shr 16 and 255) * 3 + (c shr 8 and 255) * 6 + (c and 255)) / 10

/** Número fijo entre 0 y 1 para cada punto: el dibujo sale igual siempre */
fun noise(x: Int, y: Int, s: Int = 0): Float {
    var h = x * 374761393 + y * 668265263 + s * 1274126177
    h = (h xor (h ushr 13)) * 1274126177
    return ((h xor (h ushr 16)) and 1023) / 1023f
}

class Pixels(val w: Int, val h: Int) {
    val data = IntArray(w * h)
    operator fun get(x: Int, y: Int) = data[y * w + x]
    operator fun set(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) data[y * w + x] = c }
    fun rect(x: Int, y: Int, w: Int, h: Int, c: Int) { for (j in y until y + h) for (i in x until x + w) this[i, j] = c }
}

/** Color de un punto: cara, columna, fila, ancho y alto de la cara */
typealias Paint = (Int, Int, Int, Int, Int) -> Int

/** El modelo ya armado: huesos, cubos y su textura */
class Model(val pixels: Pixels) {
    val bones = LinkedHashMap<String, Bone>()
    private var shelfX = 0
    private var shelfY = 64
    private var shelfH = 0
    private var right = false

    fun bone(name: String, parent: String, x: Float, y: Float, z: Float, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f, sway: Sway? = null): Bone {
        require(parent in bones) { "falta $parent" }
        return Bone(name, parent, floatArrayOf(x, y, z), floatArrayOf(rx, ry, rz), sway).also { bones[name] = it }
    }

    /** Aparta un lugar libre en la textura: primero la mitad de abajo y luego la esquina de arriba */
    fun reserve(w: Int, h: Int): Pair<Int, Int> {
        while (true) {
            val left = if (right) 64 else 0
            val bottom = if (right) 64 else TEX_H
            if (shelfX < left) shelfX = left
            if (shelfX + w > TEX) { shelfX = left; shelfY += shelfH; shelfH = 0 }
            if (shelfY + h <= bottom) {
                val at = shelfX to shelfY
                shelfX += w; shelfH = max(shelfH, h)
                return at
            }
            check(!right) { "No cabe en la textura" }
            right = true; shelfX = 64; shelfY = 0; shelfH = 0
        }
    }

    fun box(
        bone: Bone, x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, paint: Paint,
        rot: FloatArray = floatArrayOf(0f, 0f, 0f), pivot: FloatArray = floatArrayOf(x + w / 2, y + h / 2, z + d / 2)
    ) {
        val iw = ceil(w - 0.01f).toInt().coerceAtLeast(1); val ih = ceil(h - 0.01f).toInt().coerceAtLeast(1); val id = ceil(d - 0.01f).toInt().coerceAtLeast(1)
        val (u, v) = reserve(2 * iw + 2 * id, ih + id)
        val rects = arrayOf(
            intArrayOf(u + id, v + id, iw, ih), intArrayOf(u, v + id, id, ih), intArrayOf(u + 2 * id + iw, v + id, iw, ih),
            intArrayOf(u + id + iw, v + id, id, ih), intArrayOf(u + id, v, iw, id), intArrayOf(u + id + iw, v, iw, id)
        )
        rects.forEachIndexed { f, r -> for (j in 0 until r[3]) for (i in 0 until r[2]) pixels[r[0] + i, r[1] + j] = paint(f, i, j, r[2], r[3]) }
        val uv = Array(6) { f -> FloatArray(4) { rects[f][it].toFloat() } }
        // La cara de abajo se lee al revés, igual que en los modelos normales
        uv[DOWN][1] += uv[DOWN][3]; uv[DOWN][3] = -uv[DOWN][3]
        bone.cubes += Cube(floatArrayOf(x, y, z), floatArrayOf(w, h, d), 0f, pivot, rot, uv)
    }

    /** Lámina con dibujo fino pegada al frente de la cara */
    fun plate(bone: Bone, x: Float, y: Float, z: Float, w: Float, h: Float, art: Pixels) {
        val (u, v) = reserve(art.w, art.h)
        for (j in 0 until art.h) for (i in 0 until art.w) pixels[u + i, v + j] = art[i, j]
        val none = FloatArray(4)
        val front = floatArrayOf(u.toFloat(), v.toFloat(), art.w.toFloat(), art.h.toFloat())
        bone.cubes += Cube(floatArrayOf(x, y, z), floatArrayOf(w, h, 0f), 0f, FloatArray(3), FloatArray(3), arrayOf(front, none, none, none, none, none))
    }

    fun readBase(text: String) {
        var last: Bone? = null
        text.lineSequence().filter { it.isNotBlank() }.forEach { line ->
            val p = line.split(' ')
            if (p[0] == "B") {
                val n = p.drop(3).map { it.toFloat() }
                last = Bone(p[1], p[2].takeIf { it != "-" }, n.subList(0, 3).toFloatArray(), n.subList(3, 6).toFloatArray()).also { bones[p[1]] = it }
            } else {
                val n = p.drop(1).map { it.toFloat() }.toFloatArray()
                last!!.cubes += Cube(n.copyOfRange(0, 3), n.copyOfRange(3, 6), n[6], n.copyOfRange(7, 10), n.copyOfRange(10, 13), Array(6) { n.copyOfRange(13 + it * 4, 17 + it * 4) })
            }
        }
    }
}
