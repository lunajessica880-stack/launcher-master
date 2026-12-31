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

package com.movtery.zalithlauncher.ui.master.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRulesTest {
    private val hash = "a".repeat(64)

    @Test
    fun comparesVersionsByNumber() {
        assertTrue(UpdateRules.isNewer("v0.10.0", "0.9.9-debug"))
        assertTrue(UpdateRules.isNewer("0.6.1", "0.6"))
        assertFalse(UpdateRules.isNewer("v0.6.0", "0.6.0-debug"))
        assertFalse(UpdateRules.isNewer("0.5.9", "0.6.0"))
    }

    @Test
    fun onlyTrustsThisRepositoryWithAChecksum() {
        val good = "https://github.com/lunajessica880-stack/launcher-master/releases/download/v1/a.apk"
        assertTrue(UpdateRules.isTrusted(good, hash))
        assertFalse(UpdateRules.isTrusted(good, ""))
        assertFalse(UpdateRules.isTrusted("https://github.com/otra/cosa/releases/download/v1/a.apk", hash))
        assertFalse(UpdateRules.isTrusted(good.replace("https", "http"), hash))
    }
}
