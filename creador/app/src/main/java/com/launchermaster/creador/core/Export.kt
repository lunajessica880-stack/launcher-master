package com.launchermaster.creador.core

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.OutputStream
import java.text.Normalizer
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Escribe el modelo en un .zip que lee el mod de modelos */
object Export {
    private fun n(v: Float): String { val r = Math.round(v * 10000.0) / 10000.0; return if (r == Math.rint(r)) r.toLong().toString() else r.toString() }
    private fun list(v: FloatArray) = v.joinToString(",", "[", "]") { n(it) }
    fun quote(s: String) = buildString { append('"'); for (c in s) when { c == '"' || c == '\\' -> append('\\').append(c); c < ' ' -> append("\\u%04x".format(c.code)); else -> append(c) }; append('"') }

    fun geometry(m: Model) = buildString {
        append("""{"format_version":"1.12.0","minecraft:geometry":[{"description":{"identifier":"geometry.creador","texture_width":$TEX,"texture_height":$TEX_H,"visible_bounds_width":7,"visible_bounds_height":6,"visible_bounds_offset":[0,1.5,0]},"bones":[""")
        m.bones.values.forEachIndexed { i, b ->
            if (i > 0) append(',')
            append("{\"name\":").append(quote(b.name)); b.parent?.let { append(",\"parent\":").append(quote(it)) }
            append(",\"pivot\":").append(list(b.pivot)); if (b.rot.any { it != 0f }) append(",\"rotation\":").append(list(b.rot))
            if (b.cubes.isNotEmpty()) append(b.cubes.joinToString(",", ",\"cubes\":[", "]") { c ->
                val turn = if (c.rot.any { it != 0f }) ",\"pivot\":${list(c.pivot)},\"rotation\":${list(c.rot)}" else ""
                val grow = if (c.inflate != 0f) ",\"inflate\":${n(c.inflate)}" else ""
                val faces = listOf("north", "east", "south", "west", "up", "down").withIndex().filter { c.uv[it.index][2] != 0f && c.uv[it.index][3] != 0f }
                    .joinToString(",") { (k, name) -> val u = c.uv[k]; "\"$name\":{\"uv\":[${n(u[0])},${n(u[1])}],\"uv_size\":[${n(u[2])},${n(u[3])}]}" }
                "{\"origin\":${list(c.origin)},\"size\":${list(c.size)}$grow$turn,\"uv\":{$faces}}"
            })
            append('}')
        }
        append("]}]}")
    }

    /** El vaivén y el parpadeo van en una animación que corre siempre, junto con caminar, nadar y las demás */
    fun motion(m: Model) = buildString {
        append("\"parallel0\":{\"loop\":true,\"animation_length\":4,\"bones\":{")
        append(m.bones.values.filter { it.sway != null }.joinToString("") { b ->
            val s = b.sway!!
            quote(b.name) + ":{\"rotation\":{" + (0..16).joinToString(",") { k -> val t = k / 4f; val v = s.at(t); "\"$t\":[${n(s.x * v)},${n(s.y * v)},${n(s.z * v)}]" } + "}},"
        })
        append("\"molang\":{\"rotation\":[0,0,0]}")
        if ("Parpadeo" in m.bones) append(",\"Parpadeo\":{\"position\":[0,0,\"ysm.is_close_eyes ? -1 : 0\"]}")
        append("}},")
    }

    fun png(p: Pixels): ByteArray {
        val raw = ByteArray((p.w * 4 + 1) * p.h); var o = 0
        for (y in 0 until p.h) { raw[o++] = 0; for (x in 0 until p.w) { val c = p[x, y]; raw[o++] = (c shr 16).toByte(); raw[o++] = (c shr 8).toByte(); raw[o++] = c.toByte(); raw[o++] = (c ushr 24).toByte() } }
        val out = ByteArrayOutputStream(); val d = DataOutputStream(out); d.write(byteArrayOf(-119, 80, 78, 71, 13, 10, 26, 10))
        fun chunk(type: String, body: ByteArray) { val t = type.toByteArray(); d.writeInt(body.size); d.write(t); d.write(body); d.writeInt(CRC32().apply { update(t); update(body) }.value.toInt()) }
        chunk("IHDR", ByteArrayOutputStream().also { DataOutputStream(it).apply { writeInt(p.w); writeInt(p.h); write(byteArrayOf(8, 6, 0, 0, 0)) } }.toByteArray())
        chunk("IDAT", ByteArrayOutputStream().also { b -> DeflaterOutputStream(b).use { it.write(raw) } }.toByteArray()); chunk("IEND", ByteArray(0))
        return out.toByteArray()
    }

    /** Nombre de archivo sin acentos ni signos */
    fun fileName(name: String) = Normalizer.normalize(name, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').lowercase().take(40).ifEmpty { "modelo" } + ".zip"

    fun info(d: Design, author: String): String {
        val height = listOf("0.85", "1", "1.1")[d.height.coerceIn(0, 2)]
        return """{"spec":2,"metadata":{"name":${quote(d.name)},"tips":"Hecho con Launcher Master Creador","authors":[{"name":${quote(author.ifBlank { "Yo" })},"role":"Modelo"}]},""" +
            """"properties":{"height_scale":$height,"width_scale":$height,"free":true,"default_texture":"modelo","extra_animation":${Gestures.names()}},"files":{"player":{"model":{"main":"models/main.json","arm":"models/arm.json"},"animation":{"main":"animations/main.animation.json","tac":"animations/tac.animation.json","extra":"animations/extra.animation.json"},"texture":["textures/modelo.png"]}}}"""
    }

    fun zip(d: Design, author: String, skin: IntArray?, to: OutputStream) {
        val m = Builder.build(d, skin); val kind = Builder.kind(d)
        val anim = Builder.base("$kind.main.json").replaceFirst("\"animations\":{", "\"animations\":{" + motion(m))
        ZipOutputStream(to).use { z ->
            fun put(name: String, data: ByteArray) { z.putNextEntry(ZipEntry(name)); z.write(data); z.closeEntry() }
            put("ysm.json", info(d, author).toByteArray()); put("models/main.json", geometry(m).toByteArray()); put("models/arm.json", Builder.base("$kind.arm.json").toByteArray())
            put("animations/main.animation.json", anim.toByteArray()); put("animations/tac.animation.json", Builder.base("$kind.tac.json").toByteArray()); put("animations/extra.animation.json", Gestures.file().toByteArray()); put("textures/modelo.png", png(m.pixels))
        }
    }
}
