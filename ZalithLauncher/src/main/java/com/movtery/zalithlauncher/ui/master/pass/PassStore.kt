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

import android.os.SystemClock
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.ui.master.folder
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class PassData(
    val xp: Int = 0,
    val missions: Set<PassMission> = emptySet(),
    val titleId: String = "",
    val playXpToday: Int = 0
) {
    val level: Int get() = PassRules.level(xp, seasonRewards.size)
}

/** Avance del pase. Se guarda en el teléfono y, si la persona quiere, en su cuenta */
object PassStore {
    private const val XP = "pass_s1_xp"
    private const val MISSIONS = "pass_s1_missions"
    private const val TITLE = "pass_title"
    private const val OPEN_DAY = "pass_s1_open_day"
    private const val PLAY_DAY = "pass_s1_play_day"
    private const val PLAY_SECONDS = "pass_s1_play_seconds"
    private const val PLAY_GIVEN = "pass_s1_play_given"
    private const val GIVEN_DAY = "pass_s1_given_day"
    private const val PLAYED_EVER = "pass_s1_played"

    private val _data = MutableStateFlow(PassData())
    val data = _data.asStateFlow()

    private fun today() = LocalDate.now().toString()

    /** Revisa misiones y reparte la XP que falte. Se puede llamar las veces que sea sin dar de más */
    suspend fun refresh() = withContext(Dispatchers.IO) {
        synchronized(this@PassStore) {
            val store = launcherMMKV()
            val day = today()
            var xp = store.getInt(XP, 0)

            if (store.getString(OPEN_DAY, "") != day) {
                xp += PassRules.DAILY_OPEN_XP
                store.putString(OPEN_DAY, day)
            }

            val seconds = if (store.getString(PLAY_DAY, "") == day) store.getLong(PLAY_SECONDS, 0) else 0
            val given = if (store.getString(GIVEN_DAY, "") == day) store.getInt(PLAY_GIVEN, 0) else 0
            val extra = PassRules.playXpToGive(seconds, given)
            xp += extra
            store.putString(GIVEN_DAY, day)
            store.putInt(PLAY_GIVEN, given + extra)

            val done = store.getString(MISSIONS, "").orEmpty().split(',')
                .mapNotNull { name -> PassMission.entries.find { it.name == name } }.toMutableSet()
            PassMission.entries.filter { it !in done && isComplete(it) }.forEach {
                done += it
                xp += it.xp
            }
            store.putString(MISSIONS, done.joinToString(",") { it.name })
            store.putInt(XP, xp)

            _data.value = PassData(xp, done, store.getString(TITLE, "").orEmpty(), given + extra)
        }
    }

    private fun isComplete(mission: PassMission): Boolean {
        val versions = VersionsManager.versions.value.filter { it.isValid() }
        return runCatching {
            when (mission) {
                PassMission.INSTALL_VERSION -> versions.isNotEmpty()
                PassMission.ADD_ACCOUNT -> AccountsManager.accountsFlow.value.isNotEmpty()
                PassMission.CREATE_WORLD -> versions.any { version ->
                    version.folder(VersionFolders.SAVES).listFiles().orEmpty().any { File(it, "level.dat").isFile }
                }
                PassMission.ADD_MOD -> versions.any { version ->
                    version.folder(VersionFolders.MOD).listFiles().orEmpty().any { it.extension.equals("jar", true) }
                }
                PassMission.PLAY_ONCE -> launcherMMKV().getBoolean(PLAYED_EVER, false)
            }
        }.getOrDefault(false)
    }

    fun useTitle(id: String) {
        launcherMMKV().putString(TITLE, id)
        _data.value = _data.value.copy(titleId = id)
    }

    // --- Copia en la cuenta ---

    fun export(): JSONObject = launcherMMKV().let { store ->
        JSONObject()
            .put(XP, store.getInt(XP, 0))
            .put(MISSIONS, store.getString(MISSIONS, "").orEmpty())
            .put(TITLE, store.getString(TITLE, "").orEmpty())
            .put(OPEN_DAY, store.getString(OPEN_DAY, "").orEmpty())
            .put(PLAYED_EVER, store.getBoolean(PLAYED_EVER, false))
    }

    /** Se queda con lo más avanzado, así traer una copia vieja nunca quita niveles */
    fun import(saved: JSONObject) = synchronized(this) {
        val store = launcherMMKV()
        store.putInt(XP, maxOf(store.getInt(XP, 0), saved.optInt(XP, 0)))
        val known = PassMission.entries.map { it.name }
        val missions = (store.getString(MISSIONS, "").orEmpty().split(',') + saved.optString(MISSIONS).split(',')).filter { it in known }.toSet()
        store.putString(MISSIONS, missions.joinToString(","))
        saved.optString(TITLE).ifEmpty { null }?.let { store.putString(TITLE, it) }
        store.putString(OPEN_DAY, maxOf(store.getString(OPEN_DAY, "").orEmpty(), saved.optString(OPEN_DAY)))
        if (saved.optBoolean(PLAYED_EVER)) store.putBoolean(PLAYED_EVER, true)
    }

    // --- Tiempo de juego. Corre en el proceso del juego y lo lee el launcher ---

    private var resumedAt = 0L

    fun onGameResumed() {
        resumedAt = SystemClock.elapsedRealtime()
    }

    fun onGamePaused() {
        if (resumedAt == 0L) return
        val played = (SystemClock.elapsedRealtime() - resumedAt) / 1000
        resumedAt = 0L
        val store = launcherMMKV()
        val day = today()
        val before = if (store.getString(PLAY_DAY, "") == day) store.getLong(PLAY_SECONDS, 0) else 0
        store.putString(PLAY_DAY, day)
        store.putLong(PLAY_SECONDS, before + played)
        if (before + played >= 60) store.putBoolean(PLAYED_EVER, true)
    }
}
