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
}
