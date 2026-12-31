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

package com.movtery.zalithlauncher.ui.master.account

import com.movtery.zalithlauncher.R
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountRulesTest {
    @Test
    fun checksTheForm() {
        assertNull(AccountRules.problem("Luna_1", "a@b.com", "unaclavelarga", "unaclavelarga"))
        assertEquals(R.string.cloud_bad_username, AccountRules.problem("no válido", "a@b.com", "unaclavelarga", "unaclavelarga"))
        assertEquals(R.string.cloud_bad_email, AccountRules.problem("Luna", "ab.com", "unaclavelarga", "unaclavelarga"))
        assertEquals(R.string.cloud_bad_password, AccountRules.problem(null, "a@b.com", "corta", "corta"))
        assertEquals(R.string.cloud_not_equal, AccountRules.problem(null, "a@b.com", "unaclavelarga", "otraclavelarga"))
    }

    @Test
    fun explainsErrors() {
        assertEquals(R.string.cloud_wrong_password, AccountRules.explain(CloudError(400, "invalid_credentials")))
        assertEquals(R.string.cloud_not_approved, AccountRules.explain(CloudError(403, "not_approved")))
        assertEquals(R.string.cloud_no_internet, AccountRules.explain(IOException()))
        assertEquals(R.string.cloud_unknown, AccountRules.explain(IllegalStateException()))
    }
}
