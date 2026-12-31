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

package com.movtery.zalithlauncher.ui.master.pass

import org.junit.Assert.assertEquals
import org.junit.Test

class PassRulesTest {
    @Test
    fun levels() {
        assertEquals(1, PassRules.level(0, 20))
        assertEquals(1, PassRules.level(99, 20))
        assertEquals(2, PassRules.level(100, 20))
        assertEquals(20, PassRules.level(99_999, 20))
        assertEquals(1f, PassRules.progress(5000, 20), 0f)
    }

    @Test
    fun playXpHasADailyCapAndIsNotRepeated() {
        assertEquals(5, PassRules.playXpToGive(5 * 60 + 30, 0))
        assertEquals(0, PassRules.playXpToGive(5 * 60 + 30, 5))
        assertEquals(60, PassRules.playXpToGive(10 * 3600, 0))
        assertEquals(0, PassRules.playXpToGive(10 * 3600, 60))
    }

    @Test
    fun seasonHasTwentyRewardsAndSixSkins() {
        assertEquals(20, seasonRewards.size)
        assertEquals(6, seasonRewards.count { it is PassReward.Skin })
    }
}
