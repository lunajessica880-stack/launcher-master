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

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.game.download.engine.DownloadEngine
import com.movtery.zalithlauncher.game.download.engine.DownloadRequest
import com.movtery.zalithlauncher.path.GLOBAL_CLIENT
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.utils.network.isUsingMobileData
import com.movtery.zalithlauncher.utils.network.safeBodyAsText
import io.ktor.client.request.get
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

private const val TAG = "MasterUpdate"
private const val REPO = "lunajessica880-stack/launcher-master"
internal const val CHECK_EVERY_MILLIS = 4 * 60 * 60 * 1000L
private const val DOWNLOAD_LIMIT_MILLIS = 60 * 60 * 1000L

data class MasterRelease(
    val version: String,
    val notes: String,
    val url: String,
    val size: Long,
    val sha256: String
)

sealed interface UpdateState {
    data object None : UpdateState
    /** Hay versión nueva; con datos móviles no se baja sin preguntar */
    data class Available(val release: MasterRelease) : UpdateState
    data class Downloading(val release: MasterRelease, val progress: Float) : UpdateState
    data class Ready(val release: MasterRelease, val file: File) : UpdateState
    data class Failed(val release: MasterRelease) : UpdateState
}

object UpdateRules {
    private fun parts(version: String) = version.trim().removePrefix("v").substringBefore('-')
        .split('.').map { it.toIntOrNull() ?: 0 }

    fun isNewer(candidate: String, current: String): Boolean {
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val difference = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
            if (difference != 0) return difference > 0
        }
        return false
    }

    /** Solo se acepta una descarga de este repositorio, y con su huella para comprobarla */
    fun isTrusted(url: String, sha256: String): Boolean =
        url.startsWith("https://github.com/$REPO_PATH/releases/download/") && Regex("[0-9a-f]{64}").matches(sha256)

    internal const val REPO_PATH = REPO
}

/** Busca, baja y comprueba las versiones nuevas. Instalar siempre lo confirma la persona en Android */
object MasterUpdater {
    private const val LAST_CHECK = "master_update_last_check"
    private const val SKIPPED = "master_update_skipped"

    private val _state = MutableStateFlow<UpdateState>(UpdateState.None)
    val state = _state.asStateFlow()

    private val folder get() = File(PathManager.DIR_CACHE, "actualizacion")

    suspend fun checkOnStart(context: Context) {
        val store = launcherMMKV()
        if (_state.value != UpdateState.None) return
        if (System.currentTimeMillis() - store.getLong(LAST_CHECK, 0) < CHECK_EVERY_MILLIS) return
        val release = try {
            withContext(Dispatchers.IO) { fetch() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.warning(TAG, "Could not check for updates", e)
            return
        }
        if (release == null || store.getString(SKIPPED, "") == release.version) {
            //Con una versión pendiente se vuelve a avisar en cada inicio
            store.putLong(LAST_CHECK, System.currentTimeMillis())
            return
        }

        if (isUsingMobileData(context)) _state.value = UpdateState.Available(release)
        else download(release)
    }

    private suspend fun fetch(): MasterRelease? {
        val json = JSONObject(GLOBAL_CLIENT.get("https://api.github.com/repos/$REPO/releases/latest").safeBodyAsText())
        val version = json.getString("tag_name")
        if (!UpdateRules.isNewer(version, BuildConfig.VERSION_NAME)) return null
        val assets = json.getJSONArray("assets")
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            if (!asset.getString("name").endsWith(".apk")) continue
            val url = asset.getString("browser_download_url")
            val sha256 = asset.optString("digest").removePrefix("sha256:").lowercase()
            if (!UpdateRules.isTrusted(url, sha256)) continue
            return MasterRelease(version.removePrefix("v"), json.optString("body"), url, asset.getLong("size"), sha256)
        }
        return null
    }

    suspend fun download(release: MasterRelease) {
        _state.value = UpdateState.Downloading(release, 0f)
        _state.value = try {
            val file = withContext(Dispatchers.IO) {
                folder.mkdirs()
                val target = File(folder, "LauncherMaster-${release.version}.apk")
                folder.listFiles()?.filter { it != target }?.forEach { it.delete() }
                if (!target.isFile || target.sha256() != release.sha256) {
                    var received = 0L
                    // La APK pesa más de 200 MB: con internet lento necesita más que el límite normal
                    val finished = withTimeoutOrNull(DOWNLOAD_LIMIT_MILLIS) {
                        DownloadEngine.download(DownloadRequest(listOf(release.url), target), sizeCallback = { bytes ->
                            received += bytes
                            _state.value = UpdateState.Downloading(release, (received.toFloat() / release.size).coerceIn(0f, 1f))
                        })
                    }
                    if (finished == null) error("The update took too long to download")
                    if (target.sha256() != release.sha256) {
                        target.delete()
                        error("The downloaded update does not match its checksum")
                    }
                }
                target
            }
            UpdateState.Ready(release, file)
        } catch (e: CancellationException) {
            _state.value = UpdateState.None
            throw e
        } catch (e: Exception) {
            Logger.error(TAG, "Failed to download the update", e)
            UpdateState.Failed(release)
        }
    }

    fun later() {
        _state.value = UpdateState.None
    }

    fun skip(release: MasterRelease) {
        launcherMMKV().putString(SKIPPED, release.version)
        _state.value = UpdateState.None
    }

    /** Abre el instalador de Android; si falta el permiso, lleva a la pantalla donde se da */
    fun install(context: Context, file: File) {
        val intent = if (!context.packageManager.canRequestPackageInstalls()) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
        } else {
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(
                    FileProvider.getUriForFile(context, "${context.packageName}.provider", file),
                    "application/vnd.android.package-archive"
                )
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** Huella de un archivo, para comprobar que una descarga llegó completa */
internal fun File.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
