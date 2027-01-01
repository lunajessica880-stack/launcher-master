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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.ui.theme.ColorThemeType

enum class MasterTheme(val nameRes: Int, val color: Int) {
    AnimeBlue(R.string.master_theme_anime, 0xFF1F7BFF.toInt()),
    Sea(R.string.master_theme_sea, 0xFF19B5D8.toInt()),
    Lava(R.string.master_theme_lava, 0xFFFF7A1A.toInt()),
    Forest(R.string.master_theme_forest, 0xFF4FBF5F.toInt()),
    Night(R.string.master_theme_night, 0xFF7C78FF.toInt()),
    Berry(R.string.master_theme_berry, 0xFFE8478B.toInt()),
    Gold(R.string.master_theme_gold, 0xFFFFC83D.toInt())
}

/** Pone una vez el estilo neón al actualizar; después manda lo que elija la persona */
fun applyNeonStyleOnce() {
    val store = launcherMMKV()
    if (store.getBoolean("master_neon_applied", false)) return
    store.putBoolean("master_neon_applied", true)
    saveColor(MasterTheme.AnimeBlue.color)
}

internal fun saveColor(color: Int) {
    LauncherSettings.launcherCustomColor.save(color)
    LauncherSettings.launcherColorTheme.save(ColorThemeType.CUSTOM)
}

/** Estudio de temas: temas listos, tono y saturación, con vista previa en vivo */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MasterThemeStudio(onDismiss: () -> Unit) {
    val current = LauncherSettings.launcherCustomColor.state
    val usingCustom = LauncherSettings.launcherColorTheme.state == ColorThemeType.CUSTOM
    val start = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(LauncherSettings.launcherCustomColor.getValue(), it) }
    }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var saturation by remember { mutableFloatStateOf(start[1]) }
    var brightness by remember { mutableFloatStateOf(start[2]) }

    fun commitColor() = saveColor(Color.hsv(hue.coerceIn(0f, 360f), saturation, brightness).toArgb())

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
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
                Text(
                    text = stringResource(R.string.master_theme_studio),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.2f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MasterTheme.entries.forEach { theme ->
                                val selected = usingCustom && current == theme.color
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (selected) 1f else 0.2f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            val hsv = FloatArray(3)
                                            android.graphics.Color.colorToHSV(theme.color, hsv)
                                            hue = hsv[0]; saturation = hsv[1]; brightness = hsv[2]
                                            saveColor(theme.color)
                                        }
                                        .heightIn(min = 44.dp)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        Modifier
                                            .size(20.dp)
                                            .background(Color(theme.color), CircleShape)
                                    )
                                    Text(stringResource(theme.nameRes), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        StudioSlider(stringResource(R.string.master_theme_hue), hue, 0f..360f, { hue = it }, ::commitColor)
                        StudioSlider(stringResource(R.string.master_theme_saturation), saturation, 0f..1f, { saturation = it }, ::commitColor)
                        StudioSlider(stringResource(R.string.master_theme_brightness), brightness, 0.3f..1f, { brightness = it }, ::commitColor)
                        LoadingAnimationPicker()
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 150.dp, max = 220.dp)
                            .clip(MasterCardShape)
                    ) {
                        VoxelScenery(Modifier.fillMaxSize(), seed = 5, columns = 12)
                        MasterButton(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp),
                            onClick = {}
                        ) {
                            Text(
                                text = stringResource(R.string.main_launch_game),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                TextButton(
                    modifier = Modifier.align(Alignment.End),
                    onClick = onDismiss
                ) {
                    Text(stringResource(R.string.generic_close))
                }
            }
        }
    }
}

@Composable
private fun StudioSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onFinished,
            valueRange = range
        )
    }
}
