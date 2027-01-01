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

import org.junit.Assert.assertEquals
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
}
