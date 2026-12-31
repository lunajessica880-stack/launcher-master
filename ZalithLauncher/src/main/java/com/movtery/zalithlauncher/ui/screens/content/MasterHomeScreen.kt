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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.components.animated
import com.movtery.zalithlauncher.ui.components.rememberAnimatedContext
import com.movtery.zalithlauncher.ui.master.MasterButton
import com.movtery.zalithlauncher.ui.master.MasterCard
import com.movtery.zalithlauncher.ui.master.MasterThemeGallery
import com.movtery.zalithlauncher.ui.master.MasterThemeStudio
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.elements.VersionIconImage
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel

/** Pantalla de inicio de Launcher Master */
@Composable
fun MasterHomeScreen(
    backStackViewModel: ScreenBackStackViewModel,
    navigateToVersions: (Version) -> Unit,
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    onOpenLink: (String) -> Unit
) {
    var showStudio by rememberSaveable { mutableStateOf(false) }
    var showCards by rememberSaveable { mutableStateOf(false) }

    if (showStudio) MasterThemeStudio(onDismiss = { showStudio = false })

    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { isVisible ->
        val toDownload: () -> Unit = { backStackViewModel.navigateToDownload() }
        val toVersions: () -> Unit = {
            backStackViewModel.mainScreen.removeAndNavigateTo(
                remove = NestedNavKey.VersionSettings::class,
                screenKey = NormalNavKey.VersionsManager
            )
        }
        val toAccounts: () -> Unit = {
            backStackViewModel.mainScreen.navigateTo(
                screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
                useClassEquality = true
            )
        }

        if (showCards) {
            Column(Modifier.fillMaxSize()) {
                TextButton(onClick = { showCards = false }) {
                    Text(stringResource(R.string.master_back_home))
                }
                CompositionLocalProvider(
                    LocalUriHandler provides object : UriHandler {
                        override fun openUri(uri: String) = onOpenLink(uri)
                    }
                ) {
                    ContentMenu(
                        modifier = Modifier.weight(1f),
                        isVisible = isVisible,
                        onLaunchGame = { onLaunchGame(it) },
                        onQuickPlayServer = onQuickPlayServer,
                        onOpenVersionSettings = navigateToVersions
                    )
                }
            }
        } else {
            val current by VersionsManager.currentVersion.collectAsStateWithLifecycle()
            val versions by VersionsManager.versions.collectAsStateWithLifecycle()
            val refreshing by VersionsManager.isRefreshing.collectAsStateWithLifecycle()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .animated(rememberAnimatedContext(isVisible = isVisible))
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val valid = versions.filter { it.isValid() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1.15f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MasterLogo()
                        VersionsCard(
                            modifier = Modifier.fillMaxWidth(),
                            versions = valid.take(3),
                            current = current,
                            onSelect = { VersionsManager.saveVersion(it) },
                            onPlay = { onLaunchGame(it) },
                            onSeeAll = toVersions
                        )
                    }
                    HeroBanner(
                        modifier = Modifier
                            .weight(1f)
                            .height(260.dp)
                    )
                }

                PlayStrip(
                    version = current,
                    refreshing = refreshing,
                    onPlay = { onLaunchGame(null) },
                    onInstall = toDownload,
                    onOptions = { current?.let(navigateToVersions) ?: toVersions() }
                )

                MasterThemeGallery(
                    modifier = Modifier.fillMaxWidth(),
                    onCreate = { showStudio = true }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val panel = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                    ThemesPanel(panel, onStudio = { showStudio = true })
                    PlayersPanel(panel, onManage = toAccounts)
                    QuickSettingsPanel(panel, version = current, onVersion = toVersions)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShortcutCard(
                        modifier = Modifier.weight(1f),
                        icon = R.drawable.ic_extension_outlined,
                        title = stringResource(R.string.master_mods),
                        onClick = { backStackViewModel.navigateToDownload(backStackViewModel.downloadModScreen) }
                    )
                    ShortcutCard(
                        modifier = Modifier.weight(1f),
                        icon = R.drawable.ic_image_outlined,
                        title = stringResource(R.string.master_textures),
                        onClick = { backStackViewModel.navigateToDownload(backStackViewModel.downloadResourcePackScreen) }
                    )
                    ShortcutCard(
                        modifier = Modifier.weight(1f),
                        icon = R.drawable.ic_dashboard_outlined,
                        title = stringResource(R.string.master_my_cards),
                        onClick = { showCards = true }
                    )
                }

                StatusStrip(ready = current != null)

                Text(
                    text = stringResource(R.string.unofficial_modified_notice),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun VersionsCard(
    versions: List<Version>,
    current: Version?,
    onSelect: (Version) -> Unit,
    onPlay: (Version) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    MasterCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.master_your_versions),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            TextButton(onClick = onSeeAll) { Text(stringResource(R.string.master_see_all)) }
        }
        if (versions.isEmpty()) {
            Text(
                text = stringResource(R.string.versions_manage_no_versions),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        }
        versions.forEach { version ->
            val selected = version.getVersionName() == current?.getVersionName()
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .clip(CutCornerShape(8.dp))
                    .background(
                        if (selected) scheme.primaryContainer.copy(alpha = 0.85f)
                        else scheme.surfaceContainerHigh.copy(alpha = 0.6f)
                    )
                    .clickable { if (!selected) onSelect(version) }
                    .padding(start = 10.dp, top = 6.dp, end = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VersionIconImage(version = version, modifier = Modifier.size(28.dp))
                Text(
                    modifier = Modifier.weight(1f),
                    text = version.getVersionName(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MasterButton(onClick = { onPlay(version) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play_arrow_filled),
                        contentDescription = stringResource(R.string.main_launch_game),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutCard(
    icon: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MasterCard(modifier = modifier, onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                modifier = Modifier.size(22.dp),
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
