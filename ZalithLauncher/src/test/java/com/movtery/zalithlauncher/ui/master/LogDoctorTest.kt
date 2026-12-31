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
import org.junit.Assert.assertTrue
import org.junit.Test

class LogDoctorTest {
    private fun problems(log: String) = LogDoctor.examine(log).map { it.problem }

    @Test
    fun rendererTooOld() = assertEquals(
        listOf(LogProblem.RENDERER),
        problems("ok\nCouldn't compile vertex shader for pipeline (minecraft:core/gui): ERROR: Invalid #version\nfin")
    )

    @Test
    fun noGraphicsHidesShaderError() = assertEquals(
        listOf(LogProblem.NO_GRAPHICS),
        problems("No supported graphics backend was found.\nInvalid #version")
    )

    @Test
    fun missingFabricMod() {
        val finding = LogDoctor.examine(
            "Incompatible mods found!\n\t - Mod 'Iris' (iris) 1.8 requires version 0.6.0 or later of mod 'Sodium' (sodium), which is missing!\n"
        ).single()
        assertEquals(LogProblem.MISSING_MOD, finding.problem)
        assertEquals("Sodium", finding.detail)
    }

    @Test
    fun missingFabricApi() = assertEquals(
        "fabric-api",
        LogDoctor.examine("Mod 'X' (x) 1.0 requires any version of fabric-api, which is missing!").single().detail
    )

    @Test
    fun missingForgeMod() = assertEquals(
        "geckolib",
        LogDoctor.examine("Missing or unsupported mandatory dependencies:\n\tMod ID: 'geckolib', Requested by: 'mobs'").single().detail
    )

    @Test
    fun cleanLog() {
        assertTrue(problems("Failed to fetch user properties\nStatus: 401\nJava Exit code: 0").isEmpty())
        assertTrue(problems("").isEmpty())
    }
}
