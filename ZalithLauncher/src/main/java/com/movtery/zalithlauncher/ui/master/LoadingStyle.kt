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
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.utils.logging.Logger
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "LoadingStyle"

/** Lo que la persona cambió de la pantalla de entrada. Lo vacío quiere decir "como viene". */
data class LoadingStyle(
    val mix: Set<LoadingScene> = LoadingScene.entries.toSet(),
    val window: Boolean = true,
    val title: String = "",
    val color: Int? = null,
    val reflections: Boolean = true,
    val phrases: List<String> = emptyList()
) {
    fun toJson(): String = JSONObject()
        .put("mix", JSONArray(mix.map { it.name })).put("window", window).put("title", title).put("color", color)
        .put("reflections", reflections).put("phrases", JSONArray(phrases)).toString()

    fun save() { launcherMMKV().putString(SAVED, toJson()) }

    companion object {
        private const val SAVED = "master_loading_style"
        const val TITLE_LIMIT = 24
        private const val PHRASE_LIMIT = 120

        fun fromJson(text: String?): LoadingStyle = runCatching {
            val json = JSONObject(text!!)
            fun list(name: String) = json.getJSONArray(name).let { all -> List(all.length(), all::getString) }
            LoadingStyle(
                mix = list("mix").mapNotNull { name -> LoadingScene.entries.find { it.name == name } }.toSet().ifEmpty { LoadingScene.entries.toSet() },
                window = json.getBoolean("window"), title = json.getString("title"), color = if (json.has("color")) json.getInt("color") else null,
                reflections = json.getBoolean("reflections"), phrases = list("phrases")
            )
        }.getOrDefault(LoadingStyle())

        /** El juego corre en otro proceso, así que siempre se lee lo guardado */
        fun saved() = fromJson(launcherMMKV().getString(SAVED, null))

        fun splitPhrases(text: String) = text.lines().map { it.trim().take(PHRASE_LIMIT) }.filter { it.isNotEmpty() }.take(50)
    }
}

/** El video, foto o GIF propio. Se guarda una copia dentro de la aplicación, y el original no se toca. */
object OwnLoading {
    private fun folder(context: Context) = File(context.filesDir, "entrada")

    fun file(context: Context): File? = folder(context).listFiles().orEmpty().filter { it.extension == "video" || it.extension == "imagen" }.maxByOrNull { it.lastModified() }

    fun save(context: Context, uri: Uri): File? {
        val type = context.contentResolver.getType(uri).orEmpty()
        val kind = when {
            type.startsWith("video/") -> "video"
            type.startsWith("image/") -> "imagen"
            else -> return null
        }
        val part = File(folder(context).apply { mkdirs() }, "nuevo.part")
        return try {
            context.contentResolver.openInputStream(uri)!!.use { input -> part.outputStream().use(input::copyTo) }
            val target = File(part.parentFile, "${System.currentTimeMillis()}.$kind")
            check(part.length() > 0 && part.renameTo(target)) { "The file could not be saved" }
            folder(context).listFiles().orEmpty().filter { it != target }.forEach { it.delete() }
            target
        } catch (e: Exception) {
            Logger.warning(TAG, "Could not save the loading background", e)
            null
        } finally {
            part.delete()
        }
    }
}

private val WINDOW_COLORS = listOf(0xFFC2483A, 0xFF1F7BFF, 0xFF7C3AED, 0xFFE8478B, 0xFF2F9E5B, 0xFF19B5D8, 0xFFB8860B, 0xFF2B2F3A).map { it.toInt() }

/** Para cambiar a su gusto toda la pantalla de entrada, con una prueba a pantalla completa */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoadingStyleDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var style by remember { mutableStateOf(LoadingStyle.saved()) }
    var phrases by remember { mutableStateOf(style.phrases.joinToString("\n")) }
    var animation by remember { mutableStateOf(LoadingAnimation.chosen()) }
    var own by remember { mutableStateOf(OwnLoading.file(context)) }
    var message by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf<LoadingBackground?>(null) }

    fun change(new: LoadingStyle) { style = new; new.save() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            message = context.getString(R.string.entry_saving)
            val saved = withContext(Dispatchers.IO) { OwnLoading.save(context, uri) }
            if (saved != null) {
                own = saved
                animation = LoadingAnimation.Own
                LoadingAnimation.choose(LoadingAnimation.Own)
            }
            message = context.getString(if (saved != null) R.string.entry_saved else R.string.entry_failed)
        }
    }

    testing?.let { background ->
        Dialog(onDismissRequest = { testing = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            SceneLoadingScreen(background, style, listOf(stringResource(R.string.entry_test_details)), onClose = { testing = null })
        }
        return
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(16.dp).widthIn(max = 640.dp).fillMaxWidth(),
            shape = MasterCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.entry_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.entry_background), fontWeight = FontWeight.Bold)
                    MasterButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }) {
                        Text(stringResource(R.string.entry_own), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    if (own != null && animation != LoadingAnimation.Own) TextButton(onClick = {
                        animation = LoadingAnimation.Own
                        LoadingAnimation.choose(LoadingAnimation.Own)
                    }) { Text(stringResource(R.string.entry_use_own)) }

                    Text(stringResource(R.string.entry_mix), fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LoadingScene.entries.forEach { scene ->
                            val on = scene in style.mix
                            FilterChip(
                                selected = on,
                                //Siempre queda al menos una
                                onClick = { if (!on) change(style.copy(mix = style.mix + scene)) else if (style.mix.size > 1) change(style.copy(mix = style.mix - scene)) },
                                label = { Text(stringResource(scene.nameRes)) }
                            )
                        }
                    }
                    if (animation != LoadingAnimation.Mix) TextButton(onClick = {
                        animation = LoadingAnimation.Mix
                        LoadingAnimation.choose(LoadingAnimation.Mix)
                    }) { Text(stringResource(R.string.entry_use_mix)) }

                    StyleSwitch(stringResource(R.string.entry_window), style.window) { change(style.copy(window = it)) }
                    if (style.window) {
                        OutlinedTextField(
                            value = style.title,
                            onValueChange = { change(style.copy(title = it.take(LoadingStyle.TITLE_LIMIT))) },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text(stringResource(R.string.entry_window_title)) }
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WINDOW_COLORS.forEach { color ->
                                val on = (style.color ?: WINDOW_COLORS.first()) == color
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape).background(Color(color))
                                        .border(if (on) 3.dp else 1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = if (on) 1f else 0.3f), CircleShape)
                                        .clickable { change(style.copy(color = color)) }
                                )
                            }
                        }
                    }

                    StyleSwitch(stringResource(R.string.entry_reflections), style.reflections) { change(style.copy(reflections = it)) }
                    if (style.reflections) OutlinedTextField(
                        value = phrases,
                        onValueChange = { phrases = it; change(style.copy(phrases = LoadingStyle.splitPhrases(it))) },
                        modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 6,
                        label = { Text(stringResource(R.string.entry_phrases)) },
                        supportingText = { Text(stringResource(R.string.entry_phrases_help)) }
                    )
                }
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { LoadingStyle().let { change(it); phrases = "" } }) { Text(stringResource(R.string.entry_reset)) }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.generic_close)) }
                    MasterButton(onClick = { testing = LoadingBackground.toShow(context) ?: LoadingBackground.Animated(style.mix.random()) }) {
                        Text(stringResource(R.string.entry_test), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontWeight = FontWeight.Bold)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
