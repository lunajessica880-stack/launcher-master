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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.TaskSystem
import com.movtery.zalithlauncher.ui.master.MasterButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Barra de actualización: baja sola con Wi-Fi y al final pide un toque para instalar */
@Composable
fun MasterUpdateBar(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val state by MasterUpdater.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        //Busca al abrir y, si la app se queda abierta, otra vez cada cuatro horas
        while (true) {
            TaskSystem.applicationScope.launch { MasterUpdater.checkOnStart(context.applicationContext) }
            delay(CHECK_EVERY_MILLIS + 60_000)
        }
    }

    val release = when (val current = state) {
        UpdateState.None -> return
        is UpdateState.Available -> current.release
        is UpdateState.Downloading -> current.release
        is UpdateState.Ready -> current.release
        is UpdateState.Failed -> current.release
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        when (state) {
                            is UpdateState.Available -> R.string.update_available
                            is UpdateState.Downloading -> R.string.update_downloading
                            is UpdateState.Failed -> R.string.update_failed
                            else -> R.string.update_ready
                        },
                        release.version
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                (state as? UpdateState.Downloading)?.let { current ->
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        progress = { current.progress }
                    )
                } ?: Text(
                    text = release.notes,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (state !is UpdateState.Downloading) {
                TextButton(onClick = { MasterUpdater.skip(release) }) { Text(stringResource(R.string.update_skip)) }
                TextButton(onClick = MasterUpdater::later) { Text(stringResource(R.string.update_later)) }
                MasterButton(onClick = {
                    when (val current = state) {
                        is UpdateState.Ready -> MasterUpdater.install(context, current.file)
                        else -> TaskSystem.applicationScope.launch { MasterUpdater.download(release) }
                    }
                }) {
                    Text(
                        text = stringResource(if (state is UpdateState.Ready) R.string.update_install else R.string.update_download),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
