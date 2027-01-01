package com.launchermaster.creador.core

/** Un movimiento de una parte del cuerpo: segundo → giro (o posición) en x, y, z */
class Move(val bone: String, val keys: List<Pair<Float, FloatArray>>, val position: Boolean = false)

class Gesture(val name: String, val seconds: Float, val loop: Boolean, val moves: List<Move>)

/**
 * Gestos que se escogen dentro del juego. Caminar, correr, saltar, nadar, volar y dormir ya vienen aparte
 * y salen solos; estos son los que la persona pide con el botón de gestos.
 */
object Gestures {
    private fun turn(bone: String, vararg keys: Pair<Float, FloatArray>) = Move(bone, keys.toList())
    private fun slide(bone: String, vararg keys: Pair<Float, FloatArray>) = Move(bone, keys.toList(), true)
    private infix fun Float.to(v: FloatArray): Pair<Float, FloatArray> = Pair(this, v)
    private fun v(x: Int, y: Int = 0, z: Int = 0) = floatArrayOf(x.toFloat(), y.toFloat(), z.toFloat())
    private val rest = v(0)

    val all = listOf(
        Gesture("Saludar", 2f, false, listOf(
            turn("RightArm", 0f to rest, 0.25f to v(0, 0, 145), 1.75f to v(0, 0, 145), 2f to rest),
            turn("RightForeArm", 0.25f to rest, 0.5f to v(0, 0, 35), 0.75f to v(0, 0, -20), 1f to v(0, 0, 35), 1.25f to v(0, 0, -20), 1.5f to v(0, 0, 35), 1.75f to rest),
            turn("AllHead", 0f to rest, 0.35f to v(0, 0, 8), 1.65f to v(0, 0, 8), 2f to rest))),
        Gesture("Bailar", 2f, true, listOf(
            slide("AllBody", 0f to rest, 0.25f to v(0, 1), 0.5f to rest, 0.75f to v(0, 1), 1f to rest, 1.25f to v(0, 1), 1.5f to rest, 1.75f to v(0, 1), 2f to rest),
            turn("UpBody", 0f to v(0, -12, -6), 0.5f to v(0, 12, 6), 1f to v(0, -12, -6), 1.5f to v(0, 12, 6), 2f to v(0, -12, -6)),
            turn("AllHead", 0f to v(0, 0, 8), 0.5f to v(0, 0, -8), 1f to v(0, 0, 8), 1.5f to v(0, 0, -8), 2f to v(0, 0, 8)),
            turn("RightArm", 0f to v(0, 0, 150), 0.5f to v(-40, 0, 45), 1f to v(0, 0, 150), 1.5f to v(-40, 0, 45), 2f to v(0, 0, 150)),
            turn("LeftArm", 0f to v(-40, 0, -45), 0.5f to v(0, 0, -150), 1f to v(-40, 0, -45), 1.5f to v(0, 0, -150), 2f to v(-40, 0, -45)),
            turn("RightLeg", 0f to v(-20, 0, 4), 0.5f to v(10, 0, 4), 1f to v(-20, 0, 4), 1.5f to v(10, 0, 4), 2f to v(-20, 0, 4)),
            turn("LeftLeg", 0f to v(10, 0, -4), 0.5f to v(-20, 0, -4), 1f to v(10, 0, -4), 1.5f to v(-20, 0, -4), 2f to v(10, 0, -4)))),
        Gesture("Festejar", 2f, false, listOf(
            slide("AllBody", 0f to rest, 0.25f to v(0, 5), 0.5f to rest, 0.75f to v(0, 5), 1f to rest, 1.25f to v(0, 5), 1.5f to rest, 2f to rest),
            turn("RightArm", 0f to rest, 0.25f to v(0, 0, 155), 0.5f to v(0, 0, 130), 0.75f to v(0, 0, 155), 1f to v(0, 0, 130), 1.25f to v(0, 0, 155), 1.6f to v(0, 0, 130), 2f to rest),
            turn("LeftArm", 0f to rest, 0.25f to v(0, 0, -155), 0.5f to v(0, 0, -130), 0.75f to v(0, 0, -155), 1f to v(0, 0, -130), 1.25f to v(0, 0, -155), 1.6f to v(0, 0, -130), 2f to rest),
            turn("AllHead", 0f to rest, 0.3f to v(-12), 1.6f to v(-12), 2f to rest))),
        Gesture("Girar", 1.5f, false, listOf(
            turn("AllBody", 0f to rest, 0.375f to v(0, 90), 0.75f to v(0, 180), 1.125f to v(0, 270), 1.5f to v(0, 360)),
            slide("AllBody", 0f to rest, 0.5f to v(0, 3), 1f to v(0, 3), 1.5f to rest),
            turn("RightArm", 0f to rest, 0.3f to v(0, 0, 80), 1.2f to v(0, 0, 80), 1.5f to rest),
            turn("LeftArm", 0f to rest, 0.3f to v(0, 0, -80), 1.2f to v(0, 0, -80), 1.5f to rest))),
        Gesture("Reverencia", 2f, false, listOf(
            turn("UpBody", 0f to rest, 0.5f to v(40), 1.4f to v(40), 2f to rest),
            turn("AllHead", 0f to rest, 0.5f to v(15), 1.4f to v(15), 2f to rest),
            turn("RightArm", 0f to rest, 0.5f to v(-45, -25), 1.4f to v(-45, -25), 2f to rest),
            turn("RightForeArm", 0f to rest, 0.5f to v(-85), 1.4f to v(-85), 2f to rest),
            turn("LeftArm", 0f to rest, 0.5f to v(25, 0, -15), 1.4f to v(25, 0, -15), 2f to rest))),
        Gesture("Aplaudir", 2f, false, listOf(
            turn("RightArm", 0f to rest, 0.25f to v(-60, -10), 0.5f to v(-60, -32), 0.75f to v(-60, -10), 1f to v(-60, -32), 1.25f to v(-60, -10), 1.5f to v(-60, -32), 2f to rest),
            turn("LeftArm", 0f to rest, 0.25f to v(-60, 10), 0.5f to v(-60, 32), 0.75f to v(-60, 10), 1f to v(-60, 32), 1.25f to v(-60, 10), 1.5f to v(-60, 32), 2f to rest),
            turn("RightForeArm", 0f to rest, 0.25f to v(-30), 1.5f to v(-30), 2f to rest),
            turn("LeftForeArm", 0f to rest, 0.25f to v(-30), 1.5f to v(-30), 2f to rest))),
        Gesture("Pensar", 3f, true, listOf(
            turn("RightArm", 0f to v(-50, -35), 3f to v(-50, -35)), turn("RightForeArm", 0f to v(-95), 3f to v(-95)),
            turn("LeftArm", 0f to v(-35, 40), 3f to v(-35, 40)), turn("LeftForeArm", 0f to v(-60), 3f to v(-60)),
            turn("AllHead", 0f to v(6, 8, 6), 1.5f to v(-4, -8, 6), 3f to v(6, 8, 6)))),
        Gesture("Brincar", 1f, true, listOf(
            slide("AllBody", 0f to rest, 0.2f to v(0, 4), 0.4f to v(0, 7), 0.6f to v(0, 7), 0.8f to v(0, 4), 1f to rest),
            turn("RightArm", 0f to v(0, 0, 10), 0.5f to v(0, 0, 130), 1f to v(0, 0, 10)), turn("LeftArm", 0f to v(0, 0, -10), 0.5f to v(0, 0, -130), 1f to v(0, 0, -10)),
            turn("RightLeg", 0f to rest, 0.5f to v(0, 0, 20), 1f to rest), turn("LeftLeg", 0f to rest, 0.5f to v(0, 0, -20), 1f to rest))))

    /** Lista que enseña la rueda de gestos del mod */
    fun names() = all.withIndex().joinToString(",", "{", "}") { (i, g) -> "\"extra$i\":${Export.quote(g.name)}" }

    fun file() = all.withIndex().joinToString(",", "{\"format_version\":\"1.8.0\",\"animations\":{", "}}") { (i, g) ->
        val bones = g.moves.groupBy { it.bone }.entries.joinToString(",") { (bone, moves) ->
            Export.quote(bone) + moves.joinToString(",", ":{", "}") { m ->
                (if (m.position) "\"position\"" else "\"rotation\"") + m.keys.joinToString(",", ":{", "}") { (t, v) -> "\"$t\":[${v.joinToString(",")}]" }
            }
        }
        "\"extra$i\":{${if (g.loop) "\"loop\":true," else ""}\"animation_length\":${g.seconds},\"bones\":{$bones}}"
    }
}
