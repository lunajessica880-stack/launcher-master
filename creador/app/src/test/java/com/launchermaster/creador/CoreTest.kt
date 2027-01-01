package com.launchermaster.creador

import com.launchermaster.creador.core.*
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class CoreTest {
    @Test fun todasLasOpcionesSeArman() {
        for (p in Part.entries) for (i in p.options.indices) for (body in Part.Body.options.indices) assertTrue(Builder.build(Design().with(p, i).with(Part.Body, body)).bones.size > 40)
        Design.examples.forEach { Builder.build(it) }
        repeat(400) { Builder.build(Design.random("x", Random(it))) }
    }

    @Test fun guardarYAbrirNoPierdeNada() {
        repeat(50) { val d = Design.random("Dragón nº $it", Random(it)).copy(height = it % 3); assertEquals(d.save(), Design.load(d.save())!!.save()) }
        assertNull(Design.load("otra cosa"))
    }

    @Test fun elArchivoTraeTodo() {
        val out = ByteArrayOutputStream(); Export.zip(Design("Con \"comillas\""), "", null, out)
        val names = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { z -> while (true) { val e = z.nextEntry ?: break; names[e.name] = z.readBytes() } }
        assertEquals(setOf("ysm.json", "models/main.json", "models/arm.json", "animations/main.animation.json", "animations/tac.animation.json", "animations/extra.animation.json", "textures/modelo.png"), names.keys)
        assertTrue(names.getValue("ysm.json").decodeToString().contains("Con \\\"comillas\\\""))
        assertTrue(names.getValue("animations/main.animation.json").decodeToString().contains("parallel0"))
    }

    @Test fun losModelosListosTienenFotoArchivoYLicencia() {
        val dir = java.io.File("src/main/assets/listos"); val all = Ready.parse(java.io.File(dir, "lista.txt").readText())
        assertEquals(23, all.size)
        for (r in all) { assertTrue(r.id, java.io.File(dir, r.id + ".webp").isFile && java.io.File(dir, r.id + ".zip").isFile); assertTrue(r.license.startsWith("CC")) }
    }

    @Test fun nombresDeArchivo() { assertEquals("dragon_guardian.zip", Export.fileName("Dragón guardián!")); assertEquals("modelo.zip", Export.fileName("¿?")) }

    @Test fun elModeloSeVe() { val r = Renderer(200, 260); r.draw(Builder.build(Design()), 25f, 8f); assertTrue(r.out.count { it != 0 } > 5000) }

    @Test fun losGestosMuevenPartesQueExisten() {
        Design.examples.forEach { d -> val bones = Builder.build(d).bones.keys; Gestures.all.forEach { g -> g.moves.forEach { assertTrue(it.bone in bones) } } }
        assertTrue(Gestures.all.all { g -> g.moves.all { m -> m.keys.last().first <= g.seconds } })
    }
}
