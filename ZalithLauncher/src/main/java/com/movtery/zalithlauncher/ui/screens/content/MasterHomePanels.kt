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

package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.enums.ActionMenuSide
import com.movtery.zalithlauncher.setting.unit.BooleanSettingUnit
import com.movtery.zalithlauncher.ui.master.MasterButton
import com.movtery.zalithlauncher.ui.master.MasterCard
import com.movtery.zalithlauncher.ui.master.MasterCardShape
import com.movtery.zalithlauncher.ui.master.MasterCrown
import com.movtery.zalithlauncher.ui.master.MasterTheme
import com.movtery.zalithlauncher.ui.master.VoxelScenery
import com.movtery.zalithlauncher.ui.master.masterNeon
import com.movtery.zalithlauncher.ui.master.neon
import com.movtery.zalithlauncher.ui.master.pass.PassReward
import com.movtery.zalithlauncher.ui.master.pass.PassStore
import com.movtery.zalithlauncher.ui.master.pass.seasonRewards
import com.movtery.zalithlauncher.ui.master.saveColor
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.theme.ColorThemeType
import com.movtery.zalithlauncher.utils.network.isNetworkAvailable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val RowShape = CutCornerShape(6.dp)
private val Online = Color(0xFF36E06A)

@Composable
private fun isAnimeBlue(): Boolean =
    LauncherSettings.launcherColorTheme.state == ColorThemeType.CUSTOM &&
            LauncherSettings.launcherCustomColor.state == MasterTheme.AnimeBlue.color

/** Nombre inclinado, con halo y corona */
@Composable
internal fun MasterLogo(modifier: Modifier = Modifier) {
    val neon = masterNeon()
    val style = MaterialTheme.typography.headlineLarge.copy(
        fontSize = 34.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Black,
        fontStyle = FontStyle.Italic,
        shadow = Shadow(neon, Offset(0f, 4f), 22f)
    )
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(text = "Launcher", style = style, color = Color.White, maxLines = 1)
            Text(
                modifier = Modifier.offset(x = 26.dp, y = (-6).dp),
                text = "Master",
                style = style,
                color = lerp(neon, Color.White, 0.45f),
                maxLines = 1
            )
        }
        Spacer(Modifier.width(30.dp))
        MasterCrown(Modifier.size(width = 46.dp, height = 36.dp), color = lerp(neon, Color.White, 0.35f))
    }
}

/** Con el tema Anime Blue sale su personaje; con los demás, tu propia skin en 3D */
@Composable
internal fun HeroBanner(modifier: Modifier = Modifier) {
    val neon = masterNeon()
    Box(
        modifier = modifier
            .neon(neon, MasterCardShape)
            .clip(MasterCardShape)
            .border(1.5.dp, neon, MasterCardShape)
    ) {
        if (isAnimeBlue()) {
            Image(
                modifier = Modifier.matchParentSize(),
                painter = painterResource(R.drawable.master_anime_blue),
                contentDescription = null,
                contentScale = ContentScale.Crop
            )
        } else {
            VoxelScenery(Modifier.matchParentSize(), seed = 3, columns = 12)
            PetModelContent(modifier = Modifier.matchParentSize(), dockedSide = ActionMenuSide.END)
        }
        Text(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC030818))))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            text = stringResource(R.string.home_slogan),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            color = Color.White
        )
    }
}

/** Franja con la versión de la app, tu nivel, las opciones y el botón grande de jugar */
@Composable
internal fun PlayStrip(
    version: Version?,
    refreshing: Boolean,
    onPlay: () -> Unit,
    onInstall: () -> Unit,
    onOptions: () -> Unit
) {
    val pass by PassStore.data.collectAsStateWithLifecycle()
    val titleRes = seasonRewards.filterIsInstance<PassReward.Title>().find { it.id == pass.titleId }?.nameRes
    //Al volver del juego también suma lo jugado
    LifecycleResumeEffect(version) {
        val job = lifecycleScope.launch { PassStore.refresh() }
        onPauseOrDispose { job.cancel() }
    }

    MasterCard(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MasterCrown(Modifier.size(width = 38.dp, height = 30.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Launcher Master v" + BuildConfig.VERSION_NAME.substringBefore('-'),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.pass_level, pass.level) +
                            titleRes?.let { " · " + stringResource(it) }.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MasterButton(onClick = onOptions) {
                Icon(
                    modifier = Modifier.size(20.dp),
                    painter = painterResource(R.drawable.ic_settings_filled),
                    contentDescription = null,
                    tint = Color.White
                )
                Text(stringResource(R.string.home_options), color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (refreshing) {
                LinearProgressIndicator(Modifier.width(150.dp))
            } else {
                MasterButton(
                    modifier = Modifier.heightIn(min = 60.dp),
                    onClick = if (version != null) onPlay else onInstall
                ) {
                    Icon(
                        modifier = Modifier.size(30.dp),
                        painter = painterResource(
                            if (version != null) R.drawable.ic_play_arrow_filled else R.drawable.ic_download_2_filled
                        ),
                        contentDescription = null,
                        tint = Color.White
                    )
                    Text(
                        text = stringResource(
                            if (version != null) R.string.master_play_now else R.string.master_install_version
                        ),
                        color = Color.White,
                        style = if (version != null) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelTitle(icon: Int, text: Int) {
    Row(
        modifier = Modifier.padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ColumnScope.PanelFooter(text: Int, onClick: () -> Unit) {
    Spacer(Modifier.weight(1f))
    TextButton(modifier = Modifier.align(Alignment.CenterHorizontally), onClick = onClick) {
        Text(stringResource(text), fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
internal fun ThemesPanel(modifier: Modifier = Modifier, onStudio: () -> Unit) {
    val custom = LauncherSettings.launcherColorTheme.state == ColorThemeType.CUSTOM
    val current = LauncherSettings.launcherCustomColor.state
    MasterCard(modifier) {
        PanelTitle(R.drawable.ic_format_paint_outlined, R.string.home_themes)
        listOf(MasterTheme.AnimeBlue, MasterTheme.Night, MasterTheme.Berry, MasterTheme.Lava).forEach { theme ->
            val color = Color(theme.color)
            val active = custom && current == theme.color
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .clip(RowShape)
                    .background(color.copy(alpha = if (active) 0.35f else 0.10f))
                    .border(if (active) 1.5.dp else 1.dp, color.copy(alpha = if (active) 1f else 0.35f), RowShape)
                    .clickable(role = Role.Button) { saveColor(theme.color) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val preview = Modifier
                    .size(width = 52.dp, height = 34.dp)
                    .clip(RowShape)
                if (theme == MasterTheme.AnimeBlue) {
                    Image(painterResource(R.drawable.master_anime_blue), null, preview, contentScale = ContentScale.Crop)
                } else {
                    Box(preview.background(Brush.linearGradient(listOf(Color(0xFF030818), color, Color.White))))
                }
                Column {
                    Text(
                        text = stringResource(theme.nameRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(if (active) R.string.home_theme_active else R.string.home_theme_tap),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) Online else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        PanelFooter(R.string.master_theme_studio, onStudio)
    }
}

/** Tus cuentas guardadas en este teléfono */
@Composable
internal fun PlayersPanel(modifier: Modifier = Modifier, onManage: () -> Unit) {
    val accounts by AccountsManager.accountsFlow.collectAsStateWithLifecycle()
    val current by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    MasterCard(modifier) {
        PanelTitle(R.drawable.ic_group_filled, R.string.home_players)
        accounts.take(4).forEach { account ->
            val active = account.uniqueUUID == current?.uniqueUUID
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerFace(account = account, avatarSize = 32.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = account.username,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (active) {
                        Text(
                            text = stringResource(R.string.home_player_active),
                            style = MaterialTheme.typography.labelSmall,
                            color = Online,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!active) {
                    MasterButton(onClick = { AccountsManager.setCurrentAccount(account) }) {
                        Text(stringResource(R.string.home_player_use), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        PanelFooter(R.string.home_player_add, onManage)
    }
}

/** Ajustes de verdad, los mismos que hay en la pantalla de Ajustes */
@Composable
internal fun QuickSettingsPanel(modifier: Modifier = Modifier, version: Version?, onVersion: () -> Unit) {
    val settings = listOf(
        R.string.home_auto_java to GameSettings.autoPickJavaRuntime,
        R.string.home_fullscreen to RendererSettings.gameFullScreen,
        R.string.home_stable to RendererSettings.sustainedPerformance,
        R.string.home_fps to RendererSettings.requestMaxRefreshRate
    )
    MasterCard(modifier) {
        PanelTitle(R.drawable.ic_build_filled, R.string.home_quick)
        Row(
            modifier = Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .clip(RowShape)
                .border(1.dp, masterNeon(), RowShape)
                .clickable(role = Role.Button, onClick = onVersion)
                .heightIn(min = 44.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.home_version),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = version?.getVersionName() ?: stringResource(R.string.home_none),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        settings.forEach { (label, unit) -> QuickSwitch(label, unit) }
        PanelFooter(R.string.home_reset) { settings.forEach { (_, unit) -> unit.reset() } }
    }
}

@Composable
private fun QuickSwitch(label: Int, unit: BooleanSettingUnit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = unit.state, role = Role.Switch, onValueChange = { unit.save(it) })
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = stringResource(label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2
        )
        Switch(
            checked = unit.state,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = masterNeon(), checkedThumbColor = Color.White)
        )
    }
}

/** Estado real: si hay algo que jugar y si hay internet */
@Composable
internal fun StatusStrip(ready: Boolean) {
    val context = LocalContext.current
    var online by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            online = isNetworkAvailable(context)
            delay(5000)
        }
    }
    MasterCard(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(if (ready) R.string.home_ready else R.string.home_need_version),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                Modifier
                    .size(10.dp)
                    .background(if (online) Online else MaterialTheme.colorScheme.error, CircleShape)
            )
            Text(
                text = stringResource(if (online) R.string.home_online else R.string.home_offline),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
