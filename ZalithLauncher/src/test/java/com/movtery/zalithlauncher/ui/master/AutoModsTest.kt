/*
 * Launcher Master - versión modificada no oficial de Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 * Modificaciones de Launcher Master, 2026
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.master

import com.movtery.layer_controller.layout.ButtonIcons
import com.movtery.layer_controller.layout.loadLayoutFromString
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AutoModsTest {
    @Test
    fun prefersTheExactMod() =
        assertEquals(1, pickModTitle("sodium", listOf("Sodium Extra", "Sodium", "Reese's Sodium Options")))

    @Test
    fun ignoresSpacesAndSymbols() =
        assertEquals(0, pickModTitle("just enough items", listOf("Just Enough Items (JEI)")))

    @Test
    fun doesNotInstallSomethingElse() {
        assertNull(pickModTitle("mi mod raro", listOf("Fabric API", "Sodium")))
        assertNull(pickModTitle(" ", listOf("Sodium")))
    }

    @Test
    fun splitsNames() = assertEquals(listOf("Sodium", "Iris"), splitModNames(" Sodium, Iris\nsodium,, "))

    @Test
    fun readsTheMinecraftVersionsOfAModelMod() {
        assertEquals(listOf("26.1.1"), modelModVersions("ModelosLauncherMaster-1.1.0+mc26.1.1.jar"))
        assertEquals(listOf("26.4", "26.4.1"), modelModVersions("ModelosLauncherMaster-1.1.0+mc26.4-26.4.1.jar"))
        assertEquals(emptyList<String>(), modelModVersions("LauncherMaster-0.9.0.apk"))
    }

    @Test
    fun recognizesModelsInTheCollectionPage() {
        val page = "https://github.com/Elaina69/Yes-Steve-Model-Repo"
        val link = ModelLink.from("$page/blob/main/_Folder/My%20Fox%2B.ysm?plain=1")!!
        assertEquals("My Fox+.ysm", link.fileName)
        assertEquals("$page/raw/main/_Folder/My%20Fox%2B.ysm", link.url)
        assertEquals("a.zip", ModelLink.from("$page/raw/main/a.zip")?.fileName)
        assertNull(ModelLink.from("$page/blob/main/README.md"))
        assertNull(ModelLink.from("$page/tree/main/_Folder"))
        assertNull(ModelLink.from("https://github.com/otro/repo/blob/main/a.ysm"))
        assertNull(ModelLink.from("https://github.com.malo.com/Elaina69/Yes-Steve-Model-Repo/blob/main/a.ysm"))
    }

    @Test
    fun recognizesAModelByItsContent() {
        assertEquals("zip", modelKind(byteArrayOf(0x50, 0x4B, 3, 4, 20, 0)))
        assertEquals("ysm", modelKind(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "YSGP\r\n".toByteArray()))
        assertEquals("ysm", modelKind("YSGP".toByteArray()))
        assertNull(modelKind("<!doctype html>".toByteArray()))
        assertNull(modelKind(ByteArray(0)))
    }

    @Test
    fun theButtonsWithPicturesLoad() {
        assertEquals(18, loadLayoutFromString(java.io.File("src/main/assets/master_layout_small.json").readText()).layers.sumOf { it.normalButtons.size })
        val layout = loadLayoutFromString(java.io.File("src/main/assets/master_layout.json").readText())
        val buttons = layout.layers.flatMap { it.normalButtons }
        assertEquals(18, buttons.size)
        buttons.forEach { button -> listOf(Locale.ENGLISH, Locale.forLanguageTag("es-MX")).forEach { assertNotNull(ButtonIcons.parse(button.text.translate(it))) } }
        assertEquals("Atacar", buttons.firstNotNullOf { b -> ButtonIcons.parse(b.text.translate(Locale.forLanguageTag("es-MX")))?.second?.takeIf { it == "Atacar" } })
        assertNull(ButtonIcons.parse("Esc"))
    }

    @Test
    fun readsTheNameInsideAModel() {
        assertEquals("Ellen", ysmTitle("YSGP\r\n<name> Ellen\r\n<author> \r\n    <name> otra"))
        assertEquals("艾莲", ysmTitle("<name> 艾莲\n"))
        assertNull(ysmTitle("YSGP\n<name> .\n"))
    }

    @Test
    fun theCharacterPackIsComplete() {
        val folder = java.io.File("src/main/assets/personajes")
        val ids = folder.resolve("lista.txt").readLines().map { it.substringBefore('\t') }
        assertEquals(12, ids.size)
        ids.forEach { id ->
            assertEquals(true, folder.resolve("$id.webp").isFile)
            java.util.zip.ZipFile(folder.resolve("$id.zip")).use { zip -> listOf("ysm.json", "models/main.json", "animations/extra.animation.json").forEach { assertNotNull(zip.getEntry(it)) } }
        }
    }

    @Test
    fun everyLoadingSceneHasItsVideoAndPicture() {
        LoadingScene.entries.forEach { scene ->
            listOf("mp4", "webp").forEach { assertEquals(scene.file, true, java.io.File("src/main/assets/escenas/${scene.file}.$it").length() > 2000) }
            assertNotNull(LoadingAnimation.entries.find { it.scene == scene })
        }
    }

    @Test
    fun theLoadingStyleIsKept() {
        val style = LoadingStyle(setOf(LoadingScene.Fire), false, "Mi \"mundo\"", 0xFF7C3AED.toInt(), true, listOf("Uno", "Dos"))
        assertEquals(style, LoadingStyle.fromJson(style.toJson()))
        assertEquals(LoadingStyle(), LoadingStyle.fromJson(LoadingStyle().toJson()))
        assertEquals(LoadingStyle(), LoadingStyle.fromJson("otra cosa"))
        assertEquals(LoadingStyle(), LoadingStyle.fromJson(null))
        assertEquals(listOf("Uno", "Dos"), LoadingStyle.splitPhrases(" Uno\n\n Dos \n"))
    }
}
