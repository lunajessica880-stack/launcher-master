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

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.context.getFileName
import com.movtery.zalithlauncher.game.download.engine.DownloadEngine
import com.movtery.zalithlauncher.game.download.engine.DownloadRequest
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.game.version.mod.DISABLED_MOD_SUFFIX
import com.movtery.zalithlauncher.path.GLOBAL_CLIENT
import com.movtery.zalithlauncher.ui.master.update.UpdateRules
import com.movtery.zalithlauncher.ui.master.update.sha256
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.utils.network.isUsingMobileData
import com.movtery.zalithlauncher.utils.network.safeBodyAsText
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel
import io.ktor.client.request.get
import java.io.File
import java.util.zip.ZipFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "MasterModels"
private const val MOD_ID = "yes_steve_model"
private const val DOWNLOAD_LIMIT_MILLIS = 20 * 60 * 1000L

/** El mod de modelos para un Minecraft exacto */
data class ModelModFile(val minecraft: String, val name: String, val url: String, val size: Long, val sha256: String)

/** Los Minecraft que dice el nombre del archivo: "…+mc26.4-26.4.1.jar" sirve para 26.4 y 26.4.1 */
fun modelModVersions(fileName: String): List<String> =
    Regex("""\+mc(\d+(?:\.\d+)+(?:-\d+(?:\.\d+)+)*)\.jar$""").find(fileName)?.groupValues?.get(1)?.split('-').orEmpty()

/** Reconoce un modelo por sus primeros bytes, sin fiarse de su nombre */
fun modelKind(start: ByteArray): String? {
    val text = String(start, Charsets.ISO_8859_1)
    return when {
        text.startsWith("PK\u0003\u0004") -> "zip"
        "YSGP" in text.take(8) -> "ysm"
        else -> null
    }
}

object MasterModels {
    /**
     * Lee la lista del mod de un archivo del repositorio. La API de GitHub solo deja 60 consultas por hora en cada
     * conexión, y con datos móviles mucha gente comparte la misma: por eso queda solo como respaldo.
     */
    suspend fun find(): List<ModelModFile> = withContext(Dispatchers.IO) {
        try {
            parseCatalog(GLOBAL_CLIENT.get("https://raw.githubusercontent.com/${UpdateRules.REPO_PATH}/main/modelos/catalogo.json").safeBodyAsText())
                .ifEmpty { error("The catalog is empty") }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.warning(TAG, "Could not read the catalog, trying the GitHub API", e)
            parse(GLOBAL_CLIENT.get("https://api.github.com/repos/${UpdateRules.REPO_PATH}/releases?per_page=50").safeBodyAsText())
        }
    }

    private fun parseCatalog(text: String): List<ModelModFile> {
        val files = JSONObject(text).getJSONArray("files")
        return List(files.length(), files::getJSONObject)
            .flatMap { toFiles(it.getString("name"), it.getString("url"), it.getLong("size"), it.getString("sha256")) }
            .newestFirst()
    }

    private fun List<ModelModFile>.newestFirst() =
        sortedWith { a, b -> if (a.minecraft == b.minecraft) 0 else if (UpdateRules.isNewer(a.minecraft, b.minecraft)) -1 else 1 }

    private fun parse(text: String): List<ModelModFile> {
        val releases = JSONArray(text)
        var version = ""
        var found: List<ModelModFile> = emptyList()
        for (i in 0 until releases.length()) {
            val release = releases.getJSONObject(i)
            val tag = release.getString("tag_name").takeIf { it.startsWith("modelos-v") }?.removePrefix("modelos-v") ?: continue
            if (found.isNotEmpty() && !UpdateRules.isNewer(tag, version)) continue
            val files = release.getJSONArray("assets").let { assets -> List(assets.length(), assets::getJSONObject) }.flatMap { it.toFiles() }
            if (files.isNotEmpty()) { version = tag; found = files }
        }
        return found.newestFirst()
    }

    private fun JSONObject.toFiles() =
        toFiles(getString("name"), getString("browser_download_url"), getLong("size"), optString("digest").removePrefix("sha256:").lowercase())

    private fun toFiles(name: String, url: String, size: Long, sha256: String): List<ModelModFile> =
        if (!UpdateRules.isTrusted(url, sha256)) emptyList()
        else modelModVersions(name).map { ModelModFile(it, name, url, size, sha256) }

    /** Baja el mod, comprueba que llegó completo y solo entonces lo pone. Otras copias del mismo mod se desactivan, no se borran. */
    suspend fun install(file: ModelModFile, mods: File, onPercent: (Int) -> Unit) = withContext(Dispatchers.IO) {
        mods.mkdirs()
        val target = File(mods, file.name)
        if (!target.isFile || target.sha256() != file.sha256) {
            val part = File(mods, file.name + ".part")
            var received = 0L
            try {
                withTimeoutOrNull(DOWNLOAD_LIMIT_MILLIS) {
                    DownloadEngine.download(DownloadRequest(listOf(file.url), part), sizeCallback = { bytes ->
                        received += bytes
                        onPercent((received * 100 / file.size.coerceAtLeast(1)).toInt().coerceIn(0, 100))
                    })
                } ?: error("The download took too long")
                check(part.sha256() == file.sha256) { "The downloaded mod does not match its checksum" }
                target.delete()
                check(part.renameTo(target)) { "The mod could not be saved" }
            } finally {
                part.delete()
            }
        }
        mods.listFiles { jar -> jar.isFile && jar != target && jar.extension.equals("jar", ignoreCase = true) }.orEmpty()
            .filter { it.fabricId() == MOD_ID }
            .forEach { it.renameTo(File(mods, it.name + DISABLED_MOD_SUFFIX)) }
    }

    private fun File.fabricId(): String? = runCatching {
        ZipFile(this).use { zip -> zip.getEntry("fabric.mod.json")?.let { JSONObject(zip.getInputStream(it).bufferedReader().readText()).optString("id") } }
    }.getOrNull()

    fun hasMod(version: Version, id: String = MOD_ID): Boolean =
        File(version.getGameDir(), "mods").listFiles { jar -> jar.extension.equals("jar", ignoreCase = true) }.orEmpty().any { it.fabricId() == id }

    /** Copia un modelo del teléfono a la carpeta del mod. Devuelve su nombre, o null si no es un modelo. */
    fun add(context: Context, uri: Uri, version: Version): String? {
        val name = context.getFileName(uri) ?: return null
        return place(name, version) { part ->
            context.contentResolver.openInputStream(uri)!!.use { input -> part.outputStream().use(input::copyTo) }
        }
    }

    /** Baja un modelo de la página y lo deja en la carpeta del mod */
    suspend fun download(link: ModelLink, version: Version): String? = withContext(Dispatchers.IO) {
        place(link.fileName, version) { part ->
            withTimeoutOrNull(DOWNLOAD_LIMIT_MILLIS) { DownloadEngine.download(DownloadRequest(listOf(link.url), part)) } ?: error("The download took too long")
        }
    }

    private inline fun place(fileName: String, version: Version, fill: (File) -> Unit): String? {
        val name = fileName.replace(Regex("""[/\\:*?"<>|]"""), "_")
        val extension = name.substringAfterLast('.', "").lowercase()
        if (extension != "ysm" && extension != "zip") return null
        val folder = File(version.getGameDir(), "config/$MOD_ID/custom").apply { mkdirs() }
        val part = File(folder, "$name.part")
        try {
            fill(part)
            //Algunos modelos están publicados con la terminación equivocada: manda lo que traen adentro
            val real = kindOf(part) ?: return null
            val finalName = if (real == extension) name else name.substringBeforeLast('.') + "." + real
            val target = File(folder, finalName)
            target.delete()
            return if (part.renameTo(target)) finalName else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.warning(TAG, "Could not add the model", e)
            return null
        } finally {
            part.delete()
        }
    }

    /** "ysm" o "zip" según el contenido del archivo; null si no es un modelo */
    private fun kindOf(file: File): String? {
        val start = file.inputStream().use { input -> ByteArray(16).let { it.copyOf(input.read(it).coerceAtLeast(0)) } }
        return when (modelKind(start)) {
            "ysm" -> "ysm"
            "zip" -> "zip".takeIf {
                ZipFile(file).use { zip ->
                    zip.entries().asSequence().any { it.name.substringAfterLast('/').lowercase().let { n -> n == "ysm.json" || n == "main.json" || n.endsWith(".ysm") } }
                }
            }
            else -> null
        }
    }
}

/** Ventana para poner el mod de modelos y agregar modelos propios */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MasterModelsDialog(
    onDismiss: () -> Unit,
    submitError: (ErrorViewModel.ThrowableMessage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by AutoMods.state.collectAsStateWithLifecycle()
    val current by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    var files by remember { mutableStateOf<List<ModelModFile>?>(null) }
    var offline by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var browsing by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var added by remember { mutableIntStateOf(0) }
    //Donde van los modelos: una versión que ya tenga el mod, aunque no sea la escogida
    var home by remember { mutableStateOf<Version?>(null) }
    var looked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(current, state) {
        home = ModelLibrary.target(current)
        if (!looked && home != null) tab = 1
        looked = true
    }
    val close = {
        AutoMods.reset()
        onDismiss()
    }

    val player = home
    if (browsing && player != null) {
        ModelPageDialog(version = player, onDismiss = { browsing = false })
        return
    }

    LaunchedEffect(attempt) {
        offline = false
        try {
            val found = MasterModels.find()
            files = found
            offline = found.isEmpty()
            val mine = current?.getVersionInfo()?.minecraftVersion
            if (chosen == null) chosen = (found.find { it.minecraft == mine } ?: found.firstOrNull())?.minecraft
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.warning(TAG, "Could not look for the models mod", e)
            offline = true
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val version = home
        if (uris.isNotEmpty() && version != null) scope.launch {
            val results = withContext(Dispatchers.IO) { uris.map { uri -> uri to MasterModels.add(context, uri, version) } }
            added++
            val good = results.mapNotNull { it.second }
            val bad = results.filter { it.second == null }.map { context.getFileName(it.first).orEmpty() }
            message = listOfNotNull(
                good.takeIf { it.isNotEmpty() }?.let { context.getString(R.string.models_added, it.joinToString(", "), version.getVersionName()) },
                bad.takeIf { it.isNotEmpty() }?.let { context.getString(R.string.models_add_failed, it.joinToString(", ")) }
            ).joinToString("\n")
        }
    }

    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            shape = MasterCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.models_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (state == AutoModsState.Idle) PrimaryTabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                    listOf(R.string.models_tab_mod, R.string.models_tab_pack, R.string.models_tab_own).forEachIndexed { index, title ->
                        Tab(selected = tab == index, onClick = { tab = index }, text = { Text(stringResource(title), maxLines = 1) })
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (val now = state) {
                        AutoModsState.Idle -> if (tab == 1) CharacterPackSection(version = home, onNeedMod = { tab = 0 }) else if (tab == 2) {
                            val version = home
                            if (version == null) {
                                Text(stringResource(R.string.models_need_version))
                                MasterButton(onClick = { tab = 0 }) { Text(stringResource(R.string.pack_need_mod), color = Color.White, fontWeight = FontWeight.Bold) }
                            } else {
                                Text(stringResource(R.string.own_models_explain), style = MaterialTheme.typography.bodyMedium)
                                MasterButton(onClick = { picker.launch(arrayOf("*/*")) }) {
                                    Text(stringResource(R.string.models_add), color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = { browsing = true }) { Text(stringResource(R.string.models_more)) }
                                Text(stringResource(R.string.models_more_note), style = MaterialTheme.typography.bodySmall)
                                message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                                OwnModelsSection(version = version, refresh = added)
                            }
                        } else {
                            Text(stringResource(R.string.models_explain), style = MaterialTheme.typography.bodyMedium)
                            val list = files
                            when {
                                offline -> Text(stringResource(R.string.models_offline), color = MaterialTheme.colorScheme.error)
                                list == null -> {
                                    Text(stringResource(R.string.models_loading))
                                    LinearProgressIndicator(Modifier.fillMaxWidth())
                                }
                                else -> {
                                    Text(stringResource(R.string.models_choose), fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        list.forEach { file ->
                                            FilterChip(selected = chosen == file.minecraft, onClick = { chosen = file.minecraft }, label = { Text(file.minecraft) })
                                        }
                                    }
                                }
                            }
                            if (isUsingMobileData(context)) Text(
                                text = stringResource(R.string.download_install_warning_mobile_data),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        is AutoModsState.Working -> {
                            Text(stringResource(now.textRes, now.value))
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text(stringResource(R.string.auto_mods_can_close), style = MaterialTheme.typography.bodySmall)
                        }
                        is AutoModsState.Done -> {
                            now.lines.forEach { Text(stringResource(it.textRes, it.value)) }
                            Text(stringResource(R.string.models_done_play), fontWeight = FontWeight.Bold)
                        }
                        is AutoModsState.Failed -> Text(stringResource(now.textRes, now.value))
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = close) { Text(stringResource(R.string.generic_close)) }
                    if (state == AutoModsState.Idle && tab == 0) {
                        val file = files?.find { it.minecraft == chosen }
                        if (file != null) MasterButton(onClick = { AutoMods.startModels(context, file, submitError) }) {
                            Text(stringResource(R.string.models_start), color = Color.White, fontWeight = FontWeight.Bold)
                        } else if (offline) MasterButton(onClick = { attempt++ }) {
                            Text(stringResource(R.string.generic_retry), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
