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

import androidx.annotation.StringRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.launcherMMKV
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Animaciones para mientras abre el juego */
enum class LoadingAnimation(@param:StringRes val nameRes: Int, val scene: LoadingScene? = null) {
    Mix(R.string.scene_mix),
    Own(R.string.scene_own),
    ScenePortal(R.string.scene_portal, LoadingScene.Portal),
    SceneCave(R.string.scene_cave, LoadingScene.Cave),
    SceneSky(R.string.scene_sky, LoadingScene.Sky),
    SceneAttack(R.string.scene_attack, LoadingScene.Attack),
    SceneFire(R.string.scene_fire, LoadingScene.Fire),
    SceneShadow(R.string.scene_shadow, LoadingScene.Shadow),
    SceneLightning(R.string.scene_lightning, LoadingScene.Lightning),
    SceneIce(R.string.scene_ice, LoadingScene.Ice),
    SceneWater(R.string.scene_water, LoadingScene.Water),
    SceneWind(R.string.scene_wind, LoadingScene.Wind),
    SceneEarth(R.string.scene_earth, LoadingScene.Earth),
    ScenePack(R.string.scene_pack, LoadingScene.Pack),
    Portal(R.string.loading_portal),
    Sword(R.string.loading_sword),
    Crown(R.string.loading_crown),
    Blocks(R.string.loading_blocks),
    Cube(R.string.loading_cube);

    companion object {
        private const val SAVED = "master_loading_animation"

        /** El juego corre en otro proceso, así que siempre se lee lo guardado */
        fun chosen(): LoadingAnimation = launcherMMKV().getString(SAVED, null).let { name -> entries.find { it.name == name } } ?: Mix

        fun choose(animation: LoadingAnimation) { launcherMMKV().putString(SAVED, animation.name) }
    }
}

@Composable
fun MasterLoading(animation: LoadingAnimation, modifier: Modifier = Modifier) {
    if (animation == LoadingAnimation.Cube) {
        MasterLoadingCube(modifier)
        return
    }
    val turn by rememberInfiniteTransition(label = "MasterLoading").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (animation == LoadingAnimation.Portal) 3200 else 1800, easing = LinearEasing)),
        label = "MasterLoadingTurn"
    )
    val neon = lerp(masterNeon(), Color.White, 0.25f)
    val other = MaterialTheme.colorScheme.tertiary
    if (animation == LoadingAnimation.Crown) Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { sparks(turn, neon) }
        MasterCrown(Modifier.offset(y = (sin(turn * 2 * PI) * 5).dp).size(56.dp))
    } else Canvas(modifier) {
        when (animation) {
            LoadingAnimation.Portal -> portal(turn, neon, other)
            LoadingAnimation.Sword -> sword(turn, neon)
            else -> blocks(turn, neon)
        }
    }
}

private const val CIRCLE = (2 * PI).toFloat()

/** Un marco de bloques con un remolino de luz adentro */
private fun DrawScope.portal(turn: Float, neon: Color, other: Color) {
    val dot = size.minDimension / 12f
    val left = center.x - dot * 4
    val top = center.y - dot * 6
    for (x in 0 until 8) for (y in 0 until 12) if (x < 2 || x > 5 || y < 2 || y > 9) {
        val shine = 0.10f + 0.16f * ((x * 7 + y * 5) % 4) / 3f
        drawRect(lerp(Color(0xFF17122B), neon, shine), Offset(left + x * dot, top + y * dot), Size(dot + 0.6f, dot + 0.6f))
    }
    for (x in 2..5) for (y in 2..9) {
        val wave = 0.5f + 0.5f * sin(turn * CIRCLE + x * 1.3f + y * 0.9f + sin(turn * CIRCLE * 2 + y))
        drawRect(lerp(lerp(neon, Color(0xFF17122B), 0.45f), lerp(other, Color.White, 0.35f), wave), Offset(left + x * dot, top + y * dot), Size(dot + 0.6f, dot + 0.6f))
    }
    for (i in 0 until 7) {
        val t = (turn + i / 7f) % 1f
        val side = if (i % 2 == 0) 1 else -1
        drawRect(neon, Offset(center.x + side * dot * (4.6f + t * 1.6f), center.y + dot * (4f - i * 1.3f - t * 2f)), Size(dot * 0.45f, dot * 0.45f), alpha = 1f - t)
    }
}

/** Una espada que da tajos y deja un arco de luz */
private fun DrawScope.sword(turn: Float, neon: Color) {
    val swing = if (turn < 0.35f) turn / 0.35f else 1f - (turn - 0.35f) / 0.65f
    val ease = swing * swing * (3 - 2 * swing)
    val grip = Offset(size.width * 0.36f, size.height * 0.72f)
    val reach = size.minDimension * 0.62f
    if (turn < 0.55f) drawArc(
        neon, -75f, 100f * ease, false, grip - Offset(reach, reach), Size(reach * 2, reach * 2),
        alpha = (1f - turn / 0.55f) * 0.9f, style = Stroke(size.minDimension * 0.07f, cap = StrokeCap.Round)
    )
    rotate(-75f + 100f * ease + 90f, grip) {
        val w = size.minDimension * 0.10f
        drawPath(Path().apply {
            moveTo(grip.x - w / 2, grip.y); lineTo(grip.x - w / 2, grip.y - reach * 0.88f); lineTo(grip.x, grip.y - reach)
            lineTo(grip.x + w / 2, grip.y - reach * 0.88f); lineTo(grip.x + w / 2, grip.y); close()
        }, Color(0xFFE8F1FF))
        drawRect(Color(0xFFA9B8D6), Offset(grip.x, grip.y - reach * 0.88f), Size(w / 2, reach * 0.88f))
        drawRect(Color(0xFFFFCF3F), Offset(grip.x - w * 1.5f, grip.y), Size(w * 3, w * 0.8f))
        drawRect(Color(0xFF8C5A32), Offset(grip.x - w * 0.35f, grip.y + w * 0.8f), Size(w * 0.7f, w * 1.6f))
    }
}

/** Bloques que saltan uno tras otro */
private fun DrawScope.blocks(turn: Float, neon: Color) {
    val w = size.minDimension / 5.2f
    for (i in 0 until 4) {
        val t = (turn - i * 0.13f + 1f) % 1f
        val up = if (t < 0.45f) sin(t / 0.45f * PI.toFloat()) else 0f
        val x = center.x + (i - 2) * w * 1.25f + w * 0.12f
        val y = center.y + w * 0.9f - up * w * 2.1f
        val c = lerp(neon, Color.White, i * 0.12f)
        drawOval(Color.Black, Offset(x, center.y + w * 1.85f), Size(w, w * 0.25f), alpha = 0.35f * (1f - up * 0.7f))
        drawRect(c, Offset(x, y), Size(w, w))
        drawRect(lerp(c, Color.White, 0.45f), Offset(x, y), Size(w, w * 0.26f))
        drawRect(lerp(c, Color.Black, 0.35f), Offset(x + w * 0.78f, y + w * 0.26f), Size(w * 0.22f, w * 0.74f))
    }
}

private fun DrawScope.sparks(turn: Float, neon: Color) {
    for (i in 0 until 10) {
        val a = turn * CIRCLE + i * CIRCLE / 10
        val far = size.minDimension * (0.40f + 0.05f * sin(turn * CIRCLE * 2 + i * 2f))
        val r = size.minDimension * 0.028f * (0.6f + abs(sin(a * 1.5f)))
        drawRect(neon, center + Offset(cos(a) * far - r, sin(a) * far - r), Size(r * 2, r * 2), alpha = 0.35f + 0.65f * abs(sin(a)))
    }
}

/** En el Estudio de temas: escoger la animación, y el botón para cambiar lo demás */
@Composable
fun LoadingAnimationPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var chosen by remember { mutableStateOf(LoadingAnimation.chosen()) }
    var customizing by remember { mutableStateOf(false) }
    if (customizing) LoadingStyleDialog(onDismiss = { customizing = false; chosen = LoadingAnimation.chosen() })
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.loading_title), fontWeight = FontWeight.Bold)
        MasterButton(onClick = { customizing = true }) { Text(stringResource(R.string.entry_open), color = Color.White, fontWeight = FontWeight.Bold) }
        LoadingAnimationGrid(chosen) { animation ->
            //Sin un video o foto propia todavía, primero hay que escogerla
            if (animation == LoadingAnimation.Own && OwnLoading.file(context) == null) customizing = true
            else { chosen = animation; LoadingAnimation.choose(animation) }
        }
    }
}

/** Todas las animaciones, con su dibujo */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoadingAnimationGrid(chosen: LoadingAnimation, onChoose: (LoadingAnimation) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LoadingAnimation.entries.forEach { animation ->
            val on = animation == chosen
            Column(
                modifier = Modifier
                    .clip(MasterCardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(if (on) 2.dp else 1.dp, masterNeon().copy(alpha = if (on) 1f else 0.25f), MasterCardShape)
                    .clickable { onChoose(animation) }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val scene = animation.scene ?: LoadingScene.Pack.takeIf { animation == LoadingAnimation.Mix || animation == LoadingAnimation.Own }
                if (scene != null) ScenePicture(scene, Modifier.size(128.dp, 72.dp).clip(MasterCardShape))
                else MasterLoading(animation, Modifier.size(72.dp))
                Text(stringResource(animation.nameRes), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
