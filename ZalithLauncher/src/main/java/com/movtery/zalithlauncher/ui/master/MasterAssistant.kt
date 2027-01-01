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
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.renderer.Renderers
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.utils.copyText
import com.movtery.zalithlauncher.utils.getGpuRenderer
import com.movtery.zalithlauncher.utils.platform.getFreeMemory
import com.movtery.zalithlauncher.utils.platform.getTotalMemory
import java.io.File
import java.io.RandomAccessFile
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Arreglos que el asistente puede hacer con un toque */
enum class AssistantFix(@param:StringRes val labelRes: Int) {
    GRAPHICS(R.string.assistant_fix_graphics),
    RENDERER(R.string.assistant_fix_renderer);

    fun apply() {
        RendererSettings.renderer.save(MobileGluesRenderer.getUniqueIdentifier())
        if (this == GRAPHICS) RendererSettings.zinkPreferSystemDriver.save(true)
    }
}

data class AssistantAnswer(
    @param:StringRes val title: Int,
    @param:StringRes val text: Int,
    val detail: String? = null,
    val fix: AssistantFix? = null,
    val good: Boolean = false
)

private const val MAX_LOG_BYTES = 3L * 1024 * 1024
private const val MAX_LISTED_MODS = 6

/** Lee solo el final del registro, que es donde queda el error */
private fun readLogTail(file: File): String = RandomAccessFile(file, "r").use { input ->
    val size = minOf(input.length(), MAX_LOG_BYTES)
    input.seek(input.length() - size)
    ByteArray(size.toInt()).also(input::readFully).toString(Charsets.UTF_8)
}

private fun LogFinding.toAnswer(): AssistantAnswer = when (problem) {
    LogProblem.NO_GRAPHICS -> AssistantAnswer(R.string.assistant_graphics_title, R.string.assistant_graphics_text, fix = AssistantFix.GRAPHICS)
    LogProblem.RENDERER -> AssistantAnswer(R.string.assistant_renderer_title, R.string.assistant_renderer_text, fix = AssistantFix.RENDERER)
    LogProblem.MEMORY -> AssistantAnswer(R.string.assistant_memory_title, R.string.assistant_memory_text)
    LogProblem.JAVA_VERSION -> AssistantAnswer(R.string.assistant_java_title, R.string.assistant_java_text)
    LogProblem.MISSING_MOD -> AssistantAnswer(R.string.assistant_missing_title, R.string.assistant_missing_text, detail)
    LogProblem.INCOMPATIBLE_MODS -> AssistantAnswer(R.string.assistant_incompatible_title, R.string.assistant_incompatible_text)
    LogProblem.MOD_FAILED -> AssistantAnswer(R.string.assistant_mod_failed_title, R.string.assistant_mod_failed_text, detail)
    LogProblem.BROKEN_FILE -> AssistantAnswer(R.string.assistant_broken_title, R.string.assistant_broken_text)
    LogProblem.NATIVE_CRASH -> AssistantAnswer(R.string.assistant_native_title, R.string.assistant_native_text)
}

private suspend fun examineLog(file: File?): Pair<List<AssistantAnswer>, List<LogFinding>> = withContext(Dispatchers.IO) {
    if (file == null || !file.isFile) {
        return@withContext listOf(AssistantAnswer(R.string.assistant_no_log_title, R.string.assistant_no_log_text)) to emptyList()
    }
    val findings = LogDoctor.examine(readLogTail(file))
    findings.map { it.toAnswer() }.ifEmpty {
        listOf(AssistantAnswer(R.string.assistant_unknown_title, R.string.assistant_unknown_text))
    } to findings
}

private suspend fun examineMods(version: Version?): List<AssistantAnswer> = withContext(Dispatchers.IO) {
    if (version == null) return@withContext listOf(AssistantAnswer(R.string.assistant_no_version_title, R.string.assistant_no_version_text))
    val jars = File(VersionFolders.MOD.getDir(version.getGameDir().absolutePath))
        .listFiles { file -> file.isFile && file.extension.equals("jar", ignoreCase = true) }
        .orEmpty()
    if (jars.isEmpty()) return@withContext listOf(AssistantAnswer(R.string.assistant_mods_none_title, R.string.assistant_mods_none_text, good = true))

    val loader = version.getVersionInfo()?.primaryLoader?.loader
        ?: return@withContext listOf(AssistantAnswer(R.string.assistant_no_loader_title, R.string.assistant_no_loader_text))
    val fabricLike = loader in setOf(ModLoader.FABRIC, ModLoader.QUILT, ModLoader.LEGACY_FABRIC, ModLoader.BABRIC)

    val broken = mutableListOf<String>()
    val wrongLoader = mutableListOf<String>()
    val ids = mutableMapOf<String, MutableList<String>>()
    var needsFabricApi = false

    jars.forEach { jar ->
        runCatching {
            ZipFile(jar).use { zip ->
                val fabricEntry = zip.getEntry("fabric.mod.json")
                val isFabric = fabricEntry != null || zip.getEntry("quilt.mod.json") != null
                val isNeoForge = zip.getEntry("META-INF/neoforge.mods.toml") != null
                val isForge = zip.getEntry("META-INF/mods.toml") != null || zip.getEntry("mcmod.info") != null
                //Si no dice para qué cargador es, puede ser una biblioteca: no se marca
                if (isFabric || isForge || isNeoForge) {
                    val matches = when {
                        fabricLike -> isFabric
                        loader == ModLoader.FORGE -> isForge
                        loader == ModLoader.NEOFORGE -> isNeoForge || isForge
                        else -> true
                    }
                    if (!matches) wrongLoader += jar.name
                }
                if (fabricLike && fabricEntry != null) runCatching {
                    val json = JSONObject(zip.getInputStream(fabricEntry).bufferedReader().use { it.readText() })
                    ids.getOrPut(json.getString("id")) { mutableListOf() } += jar.name
                    val depends = json.optJSONObject("depends")
                    if (depends != null && (depends.has("fabric-api") || depends.has("fabric"))) needsFabricApi = true
                }
            }
        }.onFailure { broken += jar.name }
    }

    fun List<String>.listed() = take(MAX_LISTED_MODS).joinToString("\n") + if (size > MAX_LISTED_MODS) "\n…" else ""

    buildList {
        if (broken.isNotEmpty()) add(AssistantAnswer(R.string.assistant_mods_broken_title, R.string.assistant_mods_broken_text, broken.listed()))
        if (wrongLoader.isNotEmpty()) add(AssistantAnswer(R.string.assistant_mods_loader_title, R.string.assistant_mods_loader_text, wrongLoader.listed()))
        val repeated = ids.values.filter { it.size > 1 }.flatten()
        if (repeated.isNotEmpty()) add(AssistantAnswer(R.string.assistant_mods_repeated_title, R.string.assistant_mods_repeated_text, repeated.listed()))
        if (needsFabricApi && "fabric-api" !in ids && "fabric" !in ids && "quilted_fabric_api" !in ids) {
            add(AssistantAnswer(R.string.assistant_missing_title, R.string.assistant_missing_text, "Fabric API"))
        }
        if (isEmpty()) add(AssistantAnswer(R.string.assistant_mods_ok_title, R.string.assistant_mods_ok_text, good = true))
    }
}

private suspend fun examinePhone(context: Context, version: Version?): List<AssistantAnswer> = withContext(Dispatchers.IO) {
    val gb = 1024L * 1024 * 1024
    val gpu = getGpuRenderer()
    val freeSpace = context.getExternalFilesDir(null)?.usableSpace ?: context.filesDir.usableSpace
    buildList {
        val minecraft = version?.getVersionInfo()?.minecraftVersion
        val chosen = RendererSettings.renderer.getValue()
        if (Renderers.compatibleOrFallback(chosen, minecraft) != chosen) {
            add(AssistantAnswer(R.string.assistant_renderer_auto_title, R.string.assistant_renderer_auto_text, minecraft, good = true))
        }
        if (gpu != null && Regex("Adreno.*\\b8\\d{2}\\b").containsMatchIn(gpu) && !RendererSettings.zinkPreferSystemDriver.getValue()) {
            add(AssistantAnswer(R.string.assistant_graphics_title, R.string.assistant_driver_text, gpu, AssistantFix.GRAPHICS))
        }
        if (freeSpace < 2 * gb) add(AssistantAnswer(R.string.assistant_storage_title, R.string.assistant_storage_text))
        if (getFreeMemory(context) < gb) add(AssistantAnswer(R.string.assistant_ram_title, R.string.assistant_ram_text))
        if (none { !it.good }) {
            val summary = listOfNotNull(gpu, "${getTotalMemory(context) / gb} GB RAM", "Android ${Build.VERSION.RELEASE}").joinToString(" · ")
            add(AssistantAnswer(R.string.assistant_phone_ok_title, R.string.assistant_phone_ok_text, summary, good = true))
        }
    }
}

/** Recuerda en qué versión salió solo el asistente por última vez */
object AssistantWelcome {
    private const val SEEN = "master_assistant_seen_version"

    /** Verdadero una sola vez por versión, y nunca en una instalación nueva: ahí primero va la bienvenida */
    fun shouldOpen(context: Context): Boolean {
        val store = launcherMMKV()
        val seen = store.getInt(SEEN, 0)
        if (seen == BuildConfig.VERSION_CODE) return false
        store.putInt(SEEN, BuildConfig.VERSION_CODE)
        if (seen != 0) return true
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return info.lastUpdateTime > info.firstInstallTime
    }
}

/** Menú del asistente: revisa el arranque, los mods y el teléfono */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MasterAssistantDialog(
    onDismiss: () -> Unit,
    onGuideMods: () -> Unit,
    onAutoMods: () -> Unit,
    onModels: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var answers by remember { mutableStateOf<List<AssistantAnswer>>(emptyList()) }
    var findings by remember { mutableStateOf<List<LogFinding>>(emptyList()) }
    var working by remember { mutableStateOf(false) }
    var customizing by remember { mutableStateOf(false) }
    var testingPad by remember { mutableStateOf(false) }
    if (testingPad) {
        PadTesterDialog(onDismiss = { testingPad = false })
        return
    }
    if (customizing) {
        LoadingStyleDialog(onDismiss = { customizing = false })
        return
    }

    fun check(block: suspend () -> List<AssistantAnswer>) {
        if (working) return
        working = true
        scope.launch {
            try {
                answers = runCatching { block() }.getOrElse {
                    listOf(AssistantAnswer(R.string.assistant_failed_title, R.string.assistant_failed_text))
                }
            } finally {
                working = false
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 720.dp)
                .fillMaxWidth(),
            shape = MasterCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MasterLoadingCube(Modifier.size(48.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.assistant_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(stringResource(R.string.assistant_hello), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                FlowRow(
                    modifier = Modifier.padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AssistantButton(R.drawable.ic_play_arrow_filled, R.string.assistant_check_launch) {
                        check {
                            val (result, found) = examineLog(VersionsManager.currentVersion.value?.getLatestLog())
                            findings = found
                            result
                        }
                    }
                    AssistantButton(R.drawable.ic_extension_outlined, R.string.assistant_check_mods) {
                        check { examineMods(VersionsManager.currentVersion.value) }
                    }
                    AssistantButton(R.drawable.ic_settings_filled, R.string.assistant_check_phone) {
                        check { examinePhone(context, VersionsManager.currentVersion.value) }
                    }
                    AssistantButton(R.drawable.ic_download_2_filled, R.string.auto_mods_title, onAutoMods)
                    AssistantButton(R.drawable.ic_checkroom, R.string.models_title, onModels)
                    AssistantButton(R.drawable.ic_format_paint_outlined, R.string.entry_assistant) { customizing = true }
                    AssistantButton(R.drawable.ic_videogame_asset_outlined, R.string.pad_title) { testingPad = true }
                    AssistantButton(R.drawable.ic_help_outlined, R.string.guide_mods_start, onGuideMods)
                }
                if (working) LinearProgressIndicator(Modifier.fillMaxWidth())
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    answers.forEach { AssistantAnswerCard(it) }
                    Text(
                        text = stringResource(R.string.assistant_honest_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(modifier = Modifier.align(Alignment.End)) {
                    if (answers.isNotEmpty()) {
                        val lines = answers.map { answer ->
                            listOfNotNull(stringResource(answer.title), answer.detail).joinToString(": ")
                        }
                        TextButton(onClick = {
                            copyText(null, buildReport(lines, findings), context)
                        }) { Text(stringResource(R.string.assistant_copy)) }
                    }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.generic_close)) }
                }
            }
        }
    }
}

/** Resumen para preguntar en otra parte. No lleva el nombre del jugador ni el registro completo */
private fun buildReport(lines: List<String>, findings: List<LogFinding>): String = buildString {
    appendLine("Launcher Master ${BuildConfig.VERSION_NAME}, Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}")
    VersionsManager.currentVersion.value?.getVersionInfo()?.let { appendLine("Minecraft: ${it.getInfoString()}") }
    lines.forEach { appendLine("- $it") }
    findings.forEach { appendLine("> ${it.line}") }
}

/** Diagnóstico que sale solo en la pantalla de cierre del juego */
@Composable
fun MasterCrashAdvice(logFile: File) {
    var answers by remember { mutableStateOf<List<AssistantAnswer>>(emptyList()) }
    LaunchedEffect(logFile) {
        answers = runCatching { examineLog(logFile).first }.getOrDefault(emptyList())
    }
    if (answers.isNotEmpty()) {
        Text(
            text = stringResource(R.string.assistant_name),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        answers.forEach { AssistantAnswerCard(it) }
    }
}

@Composable
private fun AssistantButton(icon: Int, text: Int, onClick: () -> Unit) {
    MasterButton(onClick = onClick) {
        val color = Color.White
        Icon(
            modifier = Modifier.size(20.dp),
            painter = painterResource(icon),
            contentDescription = null,
            tint = color
        )
        Text(stringResource(text), color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AssistantAnswerCard(answer: AssistantAnswer) {
    val scheme = MaterialTheme.colorScheme
    var fixed by remember(answer) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (answer.good) scheme.primaryContainer.copy(alpha = 0.5f) else scheme.surfaceContainerHighest,
                RoundedCornerShape(16.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(answer.title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface
        )
        answer.detail?.let {
            Text(it, style = MaterialTheme.typography.labelLarge, color = scheme.primary)
        }
        Text(stringResource(answer.text), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
        answer.fix?.let { fix ->
            if (fixed) {
                Text(
                    text = stringResource(R.string.assistant_fixed),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary
                )
            } else {
                MasterButton(onClick = {
                    fix.apply()
                    fixed = true
                }) {
                    Text(stringResource(fix.labelRes), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
