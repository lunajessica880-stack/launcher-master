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

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeCatalogTest {
    private val folder = listOf(File("src/main/assets/temas"), File("ZalithLauncher/src/main/assets/temas")).first { it.isDirectory }
    private val themes = File(folder, "lista.txt").readLines().mapNotNull(::parseTheme)

    @Test
    fun everyThemeIsUniqueAndHasItsOwnImage() {
        assertEquals(301, themes.size)
        assertEquals(301, themes.map { it.name }.toSet().size)
        assertEquals(301, themes.map { File(folder, "%03d.webp".format(it.id)).readBytes().contentHashCode() }.toSet().size)
        assertTrue(themes.all { it.category in themeCategories.indices })
    }

    @Test
    fun searchIgnoresAccentsAndCombinesFilters() {
        assertTrue(themes.search("dragon azul", null, null).any { it.name == "Dragón Azul" })
        assertTrue(themes.search("", 9, null).all { it.category == 9 })
        assertEquals(listOf(5), themes.search("", null, setOf(5)).map { it.id })
        assertTrue(themes.search("zzz", null, null).isEmpty())
    }

    @Test
    fun ignoresBrokenLines() {
        assertNull(parseTheme("hola"))
        assertNull(parseTheme("a;1;FFFFFF;x"))
    }
}
