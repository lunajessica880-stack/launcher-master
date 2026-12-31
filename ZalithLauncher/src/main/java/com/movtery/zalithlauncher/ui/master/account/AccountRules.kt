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

object AccountRules {
    const val MIN_PASSWORD = 10

    fun problem(username: String?, email: String, password: String, again: String): Int? = when {
        username != null && !Regex("[A-Za-z0-9_]{3,16}").matches(username) -> R.string.cloud_bad_username
        !Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+").matches(email) -> R.string.cloud_bad_email
        password.length < MIN_PASSWORD -> R.string.cloud_bad_password
        password != again -> R.string.cloud_not_equal
        else -> null
    }

    fun explain(error: Throwable): Int = when {
        error !is CloudError -> if (error is java.io.IOException) R.string.cloud_no_internet else R.string.cloud_unknown
        error.code == "invalid_credentials" -> R.string.cloud_wrong_password
        error.code == "email_not_confirmed" -> R.string.cloud_confirm_first
        error.code == "otp_expired" -> R.string.cloud_code_expired
        error.code == "mfa_verification_failed" || error.code == "mfa_challenge_expired" -> R.string.cloud_wrong_code
        error.code == "weak_password" -> R.string.cloud_bad_password
        error.code == "user_already_exists" || error.code == "email_exists" -> R.string.cloud_email_taken
        error.code == "email_address_not_authorized" -> R.string.cloud_mail_pending
        error.code == "not_approved" -> R.string.cloud_not_approved
        error.code.startsWith("over_") || error.code == "P0001" -> R.string.cloud_too_many
        error.code == "unexpected_failure" -> R.string.cloud_maybe_taken
        else -> R.string.cloud_unknown
    }
}
