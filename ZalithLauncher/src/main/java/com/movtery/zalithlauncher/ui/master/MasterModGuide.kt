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

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Pasos de la guía para poner mods */
enum class ModGuideStep(val number: Int) {
    INSTALL_LOADER(1),
    CHOOSE_VERSION(1),
    GET_MODS(2),
    PLAY(3);

    companion object {
        const val TOTAL = 3

        /** Decide el paso según lo que la persona ya tiene, para no pedirle algo que ya hizo */
        fun of(hasModdedVersion: Boolean, currentIsModded: Boolean, modCount: Int): ModGuideStep = when {
            !hasModdedVersion -> INSTALL_LOADER
            !currentIsModded -> CHOOSE_VERSION
            modCount == 0 -> GET_MODS
            else -> PLAY
        }
    }
}

private data class ModGuideInfo(
    val modCount: Int = 0,
    val worldsHere: Boolean = true,
    /** Versión donde sí hay mundos, cuando la escogida no tiene */
    val worldsVersion: String? = null
)

internal fun Version.isModded(): Boolean = isValid() && getVersionInfo()?.primaryLoader?.loader?.isLoader == true

internal fun Version.folder(type: VersionFolders) = File(type.getDir(getGameDir().absolutePath))

private fun Version.hasWorlds(): Boolean =
    folder(VersionFolders.SAVES).listFiles { file -> File(file, "level.dat").isFile }?.isNotEmpty() == true

private suspend fun readGuideInfo(current: Version?, versions: List<Version>): ModGuideInfo = withContext(Dispatchers.IO) {
    if (current == null) return@withContext ModGuideInfo()
    val mods = current.folder(VersionFolders.MOD)
        .listFiles { file -> file.isFile && file.extension.equals("jar", ignoreCase = true) }
        ?.size ?: 0
    val worldsHere = current.hasWorlds()
    ModGuideInfo(
        modCount = mods,
        worldsHere = worldsHere,
        worldsVersion = if (worldsHere) null else versions
            .firstOrNull { it.isValid() && it.getVersionName() != current.getVersionName() && it.hasWorlds() }
            ?.getVersionName()
    )
}

/**
 * Barra que acompaña a la persona por la app mientras pone mods.
 * Avanza sola cuando detecta que el paso ya está hecho.
 */
@Composable
fun MasterModGuideBar(
    toInstallVersion: () -> Unit,
    toMods: () -> Unit,
    onPlay: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val current by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    var info by remember { mutableStateOf(ModGuideInfo()) }

    LaunchedEffect(versions, current) {
        while (true) {
            info = runCatching { readGuideInfo(current, versions) }.getOrDefault(info)
            delay(3.seconds)
        }
    }

    val modded = remember(versions) { versions.filter { it.isModded() } }
    val currentIsModded = remember(current, versions) { current?.isModded() == true }
    val step = ModGuideStep.of(modded.isNotEmpty(), currentIsModded, info.modCount)
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = scheme.surfaceContainerHighest,
        contentColor = scheme.onSurface
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.guide_mods_step, step.number, ModGuideStep.TOTAL) + " " + stringResource(
                        when (step) {
                            ModGuideStep.INSTALL_LOADER -> R.string.guide_mods_install_title
                            ModGuideStep.CHOOSE_VERSION -> R.string.guide_mods_choose_title
                            ModGuideStep.GET_MODS -> R.string.guide_mods_get_title
                            ModGuideStep.PLAY -> R.string.guide_mods_play_title
                        }
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when (step) {
                        ModGuideStep.INSTALL_LOADER -> stringResource(R.string.guide_mods_install_text)
                        ModGuideStep.CHOOSE_VERSION -> stringResource(R.string.guide_mods_choose_text)
                        ModGuideStep.GET_MODS -> stringResource(
                            R.string.guide_mods_get_text,
                            current?.getVersionInfo()?.getInfoString().orEmpty()
                        )
                        ModGuideStep.PLAY -> info.worldsVersion?.let {
                            stringResource(R.string.guide_mods_play_other_world, info.modCount, it)
                        } ?: stringResource(R.string.guide_mods_play_text, info.modCount)
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                if (step == ModGuideStep.CHOOSE_VERSION) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        modded.forEach { version ->
                            TextButton(onClick = { VersionsManager.saveVersion(version) }) {
                                Text(version.getVersionName())
                            }
                        }
                    }
                }
            }
            when (step) {
                ModGuideStep.INSTALL_LOADER -> GuideButton(R.string.guide_mods_take_me, toInstallVersion)
                ModGuideStep.CHOOSE_VERSION -> Unit
                ModGuideStep.GET_MODS -> GuideButton(R.string.guide_mods_take_me, toMods)
                ModGuideStep.PLAY -> {
                    TextButton(onClick = toMods) { Text(stringResource(R.string.guide_mods_more)) }
                    GuideButton(R.string.master_play_now) {
                        onClose()
                        onPlay()
                    }
                }
            }
            IconButton(onClick = onClose) {
                Icon(
                    modifier = Modifier.size(20.dp),
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.guide_mods_close)
                )
            }
        }
    }
}

@Composable
private fun GuideButton(text: Int, onClick: () -> Unit) {
    MasterButton(onClick = onClick) {
        Text(
            text = stringResource(text),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
