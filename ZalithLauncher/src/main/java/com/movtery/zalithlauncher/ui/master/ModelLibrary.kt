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
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.utils.logging.Logger
import java.io.File
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

private const val TAG = "ModelLibrary"

/** Un modelo que ya está en el juego. [gestures] es null cuando el archivo no deja leer esa lista. */
data class OwnModel(val path: String, val title: String, val enabled: Boolean, val gestures: List<String>?)

/** Lee el nombre que trae escrito un .ysm al principio; null si no trae */
fun ysmTitle(start: String): String? =
    Regex("""<name>[ \t]*([^\r\n]+)""").find(start)?.groupValues?.get(1)?.trim()?.takeIf { title -> title.any(Char::isLetterOrDigit) }

/** Los modelos que están en la carpeta del mod, y el paquete de personajes que trae la aplicación */
object ModelLibrary {
    private const val PACK_ASSETS = "personajes"
    const val PACK_FOLDER = "launcher_master"

    private fun Version.models(name: String) = File(getGameDir(), "config/yes_steve_model/$name")
    private val Version.on get() = models("custom")

    //Aquí esperan los modelos apagados: el mod solo lee "custom", así que no se borra nada
    private val Version.off get() = models("apagados")

    /** La versión donde van los modelos: la escogida si tiene el mod, o la primera que lo tenga */
    suspend fun target(current: Version?): Version? = withContext(Dispatchers.IO) {
        (listOfNotNull(current) + VersionsManager.versions.value).firstOrNull { it.isValid() && MasterModels.hasMod(it) }
    }

    fun characters(context: Context): List<Pair<String, String>> =
        context.assets.open("$PACK_ASSETS/lista.txt").bufferedReader().readLines().filter { '\t' in it }.map { it.substringBefore('\t') to it.substringAfter('\t') }

    fun hasPack(version: Version) = File(version.on, "$PACK_FOLDER/ysm-pack.json").isFile

    /** Pone el paquete de personajes. Los que la persona apagó siguen apagados. */
    fun placePack(context: Context, version: Version) {
        val folder = File(version.on, PACK_FOLDER).apply { mkdirs() }
        val files = context.assets.list(PACK_ASSETS).orEmpty().filter { it.endsWith(".zip") || it == "ysm-pack.png" } + "ysm-pack.json"
        files.filterNot { File(version.off, "$PACK_FOLDER/$it").isFile }.forEach { name ->
            val part = File(folder, "$name.part")
            try {
                context.assets.open("$PACK_ASSETS/$name").use { input -> part.outputStream().use(input::copyTo) }
                val target = File(folder, name)
                target.delete()
                check(part.renameTo(target)) { "Could not save $name" }
            } finally {
                part.delete()
            }
        }
    }

    /** Después de actualizar: quien ya tenía el mod recibe el paquete sin hacer nada */
    suspend fun placePackWhereMissing(context: Context) = withContext(Dispatchers.IO) {
        val versions = withTimeoutOrNull(60_000) { VersionsManager.versions.first { it.isNotEmpty() } }.orEmpty()
        versions.filter { it.isValid() && !hasPack(it) && MasterModels.hasMod(it) }.forEach { version ->
            runCatching { placePack(context, version) }.onFailure { Logger.warning(TAG, "Could not place the character pack", it) }
        }
    }

    fun list(context: Context, version: Version): List<OwnModel> {
        val names = characters(context).toMap()
        fun read(root: File, enabled: Boolean) = root.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in setOf("ysm", "zip") }
            .map { file ->
                val path = file.relativeTo(root).invariantSeparatorsPath
                val info = if (file.extension.equals("zip", true)) readZip(file) else null
                val title = names[file.nameWithoutExtension].takeIf { path.startsWith("$PACK_FOLDER/") } ?: info?.first ?: file.nameWithoutExtension
                OwnModel(path, title, enabled, info?.second)
            }.toList()
        return (read(version.on, true) + read(version.off, false)).sortedWith(compareBy({ it.path.startsWith("$PACK_FOLDER/") }, { it.title.lowercase() }))
    }

    private fun readZip(file: File): Pair<String?, List<String>?>? = runCatching {
        ZipFile(file).use { zip ->
            val entry = zip.entries().asSequence().firstOrNull { it.name.substringAfterLast('/') == "ysm.json" } ?: return@use null
            val root = JSONObject(zip.getInputStream(entry).bufferedReader().readText())
            val gestures = root.optJSONObject("properties")?.optJSONObject("extra_animation")
                ?.let { all -> all.keys().asSequence().map { all.optString(it) }.filter { it.isNotBlank() && !it.startsWith("#") }.toList() }.orEmpty()
            root.optJSONObject("metadata")?.optString("name")?.takeIf { it.isNotBlank() } to gestures
        }
    }.getOrNull()

    fun describe(version: Version, model: OwnModel): String? {
        if (!model.path.endsWith(".ysm", true)) return null
        val file = File(if (model.enabled) version.on else version.off, model.path)
        return runCatching { file.inputStream().use { input -> ByteArray(4096).let { String(it, 0, input.read(it).coerceAtLeast(0)) } } }.getOrNull()?.let(::ysmTitle)
    }

    fun setEnabled(version: Version, model: OwnModel, enabled: Boolean): Boolean {
        val from = File(if (model.enabled) version.on else version.off, model.path)
        val to = File(if (enabled) version.on else version.off, model.path)
        if (from == to) return true
        if (to.exists()) return false
        to.parentFile?.mkdirs()
        return from.renameTo(to)
    }
}

/** Los personajes que trae la aplicación, con su dibujo */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterPackSection(version: Version?, onNeedMod: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var placed by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val characters by produceState(emptyList<Triple<String, String, ImageBitmap?>>()) {
        value = withContext(Dispatchers.IO) {
            ModelLibrary.characters(context).map { (id, name) ->
                Triple(id, name, runCatching { context.assets.open("personajes/$id.webp").use(BitmapFactory::decodeStream)?.asImageBitmap() }.getOrNull())
            }
        }
    }
    LaunchedEffect(version) { placed = version != null && withContext(Dispatchers.IO) { ModelLibrary.hasPack(version) } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.pack_explain), style = MaterialTheme.typography.bodyMedium)
        when {
            version == null -> MasterButton(onClick = onNeedMod) { Text(stringResource(R.string.pack_need_mod), color = Color.White, fontWeight = FontWeight.Bold) }
            placed -> Text(stringResource(R.string.pack_ready, version.getVersionName()), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            else -> MasterButton(onClick = {
                scope.launch {
                    val done = withContext(Dispatchers.IO) {
                        runCatching { ModelLibrary.placePack(context, version) }.onFailure { Logger.warning(TAG, "Could not place the character pack", it) }.isSuccess
                    }
                    placed = done
                    failed = !done
                }
            }) { Text(stringResource(R.string.pack_place), color = Color.White, fontWeight = FontWeight.Bold) }
        }
        if (failed) Text(stringResource(R.string.pack_failed), color = MaterialTheme.colorScheme.error)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            characters.forEach { (_, name, picture) ->
                Column(modifier = Modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (picture != null) Image(bitmap = picture, contentDescription = null, modifier = Modifier.height(112.dp))
                    Text(name, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
        Text(stringResource(R.string.pack_moves), style = MaterialTheme.typography.bodySmall)
    }
}

/** Todos los modelos que ya están en el juego, para prenderlos o apagarlos */
@Composable
fun OwnModelsSection(version: Version, refresh: Int) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var changes by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var models by remember { mutableStateOf<List<Pair<OwnModel, String?>>?>(null) }
    LaunchedEffect(version, refresh, changes) {
        models = withContext(Dispatchers.IO) { ModelLibrary.list(context, version).map { it to ModelLibrary.describe(version, it) } }
    }
    val list = models ?: return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.own_models_title, list.count { it.first.enabled }, version.getVersionName()), fontWeight = FontWeight.Bold)
        if (failed) Text(stringResource(R.string.own_models_failed), color = MaterialTheme.colorScheme.error)
        if (list.isEmpty()) Text(stringResource(R.string.own_models_empty), style = MaterialTheme.typography.bodyMedium)
        list.forEach { (model, inside) ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(listOfNotNull(model.title, inside).distinct().joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val gestures = model.gestures
                    Text(
                        text = when {
                            gestures == null -> stringResource(R.string.own_models_moves_own)
                            gestures.isEmpty() -> stringResource(R.string.own_models_moves_basic)
                            else -> stringResource(R.string.own_models_moves_count, gestures.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = model.enabled, onCheckedChange = { on ->
                    scope.launch {
                        failed = !withContext(Dispatchers.IO) { ModelLibrary.setEnabled(version, model, on) }
                        changes++
                    }
                })
            }
        }
        if (list.isNotEmpty()) Text(stringResource(R.string.own_models_note), style = MaterialTheme.typography.bodySmall)
    }
}
