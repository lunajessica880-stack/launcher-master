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
import org.junit.Test

class ModGuideStepTest {
    @Test
    fun followsWhatIsAlreadyDone() {
        assertEquals(ModGuideStep.INSTALL_LOADER, ModGuideStep.of(false, false, 0))
        assertEquals(ModGuideStep.CHOOSE_VERSION, ModGuideStep.of(true, false, 5))
        assertEquals(ModGuideStep.GET_MODS, ModGuideStep.of(true, true, 0))
        assertEquals(ModGuideStep.PLAY, ModGuideStep.of(true, true, 1))
    }
}
