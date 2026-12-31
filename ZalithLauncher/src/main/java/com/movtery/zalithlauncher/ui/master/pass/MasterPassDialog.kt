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

package com.movtery.zalithlauncher.ui.master.pass

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.petlib.PetAnimation
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.isLocalAccount
import com.movtery.zalithlauncher.game.account.isMicrosoftAccount
import com.movtery.zalithlauncher.game.account.wardrobe.skin.AccountSkinStore
import com.movtery.zalithlauncher.game.account.wardrobe.skin.SkinModelType
import com.movtery.zalithlauncher.game.account.wardrobe.skin.toArmModel
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.components.PetModelView
import com.movtery.zalithlauncher.ui.master.MasterButton
import com.movtery.zalithlauncher.ui.master.MasterCardShape
import com.movtery.zalithlauncher.ui.theme.ColorThemeType
import com.movtery.zalithlauncher.utils.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private suspend fun loadSkin(context: Context, asset: String): ByteArray? = withContext(Dispatchers.IO) {
    runCatching { context.assets.open("pase/$asset.png").use { it.readBytes() } }.getOrNull()
}

/** Guarda el skin en el guardarropa y se lo pone a la cuenta escogida */
private suspend fun wearSkin(context: Context, asset: String): Int {
    val png = loadSkin(context, asset) ?: return R.string.pass_skin_failed
    return try {
        val entry = AccountSkinStore.importSkin(png, SkinModelType.STEVE).entry
        val account = AccountsManager.currentAccountFlow.value ?: return R.string.pass_skin_saved
        when {
            account.isLocalAccount() -> AccountSkinStore.applyLibrary(account, entry.sha256)
            account.isMicrosoftAccount() -> AccountSkinStore.applyUpload(account, png, SkinModelType.STEVE)
            else -> return R.string.pass_skin_saved
        }
        R.string.pass_skin_worn
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Logger.error("Pass", "Failed to wear the skin $asset", e)
        R.string.pass_skin_failed
    }
}

/** Pase gratis: nivel, misiones y premios */
@Composable
fun MasterPassDialog(onDismiss: () -> Unit) {
    val data by PassStore.data.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    LaunchedEffect(Unit) {
        PassStore.refresh()
        list.scrollToItem((PassStore.data.value.level - 1).coerceAtLeast(0))
    }
    val scheme = MaterialTheme.colorScheme

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .padding(12.dp)
                .widthIn(max = 980.dp)
                .fillMaxWidth(),
            shape = MasterCardShape,
            color = scheme.surfaceContainerLow,
            contentColor = scheme.onSurface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.pass_season),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black
                        )
                        Text(stringResource(R.string.pass_free), style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.generic_close)) }
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pass_level, data.level),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        LinearProgressIndicator(
                            modifier = Modifier.weight(1f),
                            progress = { PassRules.progress(data.xp, seasonRewards.size) }
                        )
                        Text("${data.xp} XP", style = MaterialTheme.typography.labelLarge)
                    }

                    LazyRow(
                        state = list,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(seasonRewards) { index, reward ->
                            RewardCard(level = index + 1, reward = reward, unlocked = data.level > index, data = data)
                        }
                    }

                    Text(
                        text = stringResource(R.string.pass_missions),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    MissionRow(stringResource(R.string.pass_daily_open), PassRules.DAILY_OPEN_XP.toString(), true)
                    MissionRow(
                        text = stringResource(R.string.pass_daily_play),
                        xp = "${data.playXpToday}/${PassRules.DAILY_PLAY_XP_CAP}",
                        done = data.playXpToday >= PassRules.DAILY_PLAY_XP_CAP
                    )
                    PassMission.entries.forEach { mission ->
                        MissionRow(stringResource(mission.textRes), mission.xp.toString(), mission in data.missions)
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionRow(text: String, xp: String, done: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainerHigh, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(modifier = Modifier.weight(1f), text = text, style = MaterialTheme.typography.bodyMedium)
        Text("+$xp XP", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
        if (done) Icon(
            modifier = Modifier.size(20.dp),
            painter = painterResource(R.drawable.ic_check),
            contentDescription = stringResource(R.string.pass_done),
            tint = scheme.primary
        )
    }
}

@Composable
private fun RewardCard(level: Int, reward: PassReward, unlocked: Boolean, data: PassData) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .width(138.dp)
            .background(if (unlocked) scheme.primaryContainer.copy(alpha = 0.6f) else scheme.surfaceContainerHigh, shape)
            .border(1.dp, scheme.primary.copy(alpha = if (unlocked) 0.9f else 0.15f), shape)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(stringResource(R.string.pass_level, level), style = MaterialTheme.typography.labelMedium)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .alpha(if (unlocked) 1f else 0.55f),
            contentAlignment = Alignment.Center
        ) {
            when (reward) {
                is PassReward.Skin -> {
                    val png by produceState<ByteArray?>(null, reward.asset) { value = loadSkin(context, reward.asset) }
                    png?.let {
                        PetModelView(
                            modifier = Modifier.fillMaxSize(),
                            skin = it,
                            arm = SkinModelType.STEVE.toArmModel(),
                            yaw = 0.5f,
                            animation = PetAnimation.Idle,
                            gazeEnabled = false,
                            useGpu = false
                        )
                    }
                }
                is PassReward.Theme -> Box(
                    Modifier
                        .size(56.dp)
                        .background(Color(reward.color), CircleShape)
                )
                is PassReward.Title -> Icon(
                    modifier = Modifier.size(48.dp),
                    painter = painterResource(R.drawable.ic_star_filled),
                    contentDescription = null,
                    tint = scheme.primary
                )
            }
        }
        Text(
            text = stringResource(
                when (reward) {
                    is PassReward.Skin -> R.string.pass_kind_skin
                    is PassReward.Theme -> R.string.pass_kind_theme
                    is PassReward.Title -> R.string.pass_kind_title
                }
            ),
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            text = stringResource(reward.nameRes),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (unlocked) {
            MasterButton(onClick = {
                when (reward) {
                    is PassReward.Title -> PassStore.useTitle(if (data.titleId == reward.id) "" else reward.id)
                    is PassReward.Theme -> {
                        LauncherSettings.launcherCustomColor.save(reward.color)
                        LauncherSettings.launcherColorTheme.save(ColorThemeType.CUSTOM)
                    }
                    is PassReward.Skin -> scope.launch {
                        Toast.makeText(context, wearSkin(context, reward.asset), Toast.LENGTH_LONG).show()
                    }
                }
            }) {
                Text(
                    text = stringResource(
                        if (reward is PassReward.Title && data.titleId == reward.id) R.string.pass_remove else R.string.pass_use
                    ),
                    color = scheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Text(
                modifier = Modifier.padding(vertical = 14.dp),
                text = stringResource(R.string.pass_locked),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
