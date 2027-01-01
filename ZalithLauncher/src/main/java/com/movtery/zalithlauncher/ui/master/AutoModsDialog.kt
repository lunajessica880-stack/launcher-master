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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.movtery.zalithlauncher.utils.network.isUsingMobileData
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel

/** Ventana del modo automático. El trabajo sigue aunque la persona la cierre */
@Composable
fun AutoModsDialog(
    onDismiss: () -> Unit,
    submitError: (ErrorViewModel.ThrowableMessage) -> Unit
) {
    val context = LocalContext.current
    val state by AutoMods.state.collectAsStateWithLifecycle()
    var names by rememberSaveable { mutableStateOf("") }
    val close = {
        AutoMods.reset()
        onDismiss()
    }

    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(
            modifier = Modifier
                .safeDrawingPadding() //El teclado no debe tapar el botón
                .padding(16.dp)
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            shape = MasterCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.auto_mods_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (val current = state) {
                        AutoModsState.Idle -> {
                            OutlinedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = names,
                                onValueChange = { names = it },
                                label = { Text(stringResource(R.string.auto_mods_names)) },
                                placeholder = { Text("Sodium, Iris") }
                            )
                            Text(stringResource(R.string.auto_mods_explain), style = MaterialTheme.typography.bodyMedium)
                            if (isUsingMobileData(context)) {
                                Text(
                                    text = stringResource(R.string.download_install_warning_mobile_data),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        is AutoModsState.Working -> {
                            Text(stringResource(current.textRes, current.value))
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text(stringResource(R.string.auto_mods_can_close), style = MaterialTheme.typography.bodySmall)
                        }
                        is AutoModsState.Done -> {
                            current.lines.forEach { Text(stringResource(it.textRes, it.value)) }
                            Text(stringResource(R.string.auto_mods_done_play), fontWeight = FontWeight.Bold)
                        }
                        is AutoModsState.Failed -> Text(stringResource(current.textRes, current.value))
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = close) { Text(stringResource(R.string.generic_close)) }
                    if (state == AutoModsState.Idle) {
                        MasterButton(onClick = { AutoMods.start(context, splitModNames(names), submitError) }) {
                            Text(
                                text = stringResource(R.string.auto_mods_start),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
