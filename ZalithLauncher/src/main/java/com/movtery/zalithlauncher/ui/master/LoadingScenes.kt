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
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.movtery.zalithlauncher.BuildKeys
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.components.VideoPlayer
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.delay

/** Escenas animadas a pantalla completa para mientras abre el juego. Cada video se repite sin corte. */
enum class LoadingScene(val file: String, @param:StringRes val nameRes: Int) {
    Portal("portal", R.string.scene_portal),
    Cave("cueva", R.string.scene_cave),
    Sky("cielo", R.string.scene_sky),
    Attack("ataque", R.string.scene_attack),
    Fire("fuego", R.string.scene_fire),
    Shadow("sombras", R.string.scene_shadow),
    Lightning("rayo", R.string.scene_lightning),
    Ice("hielo", R.string.scene_ice),
    Water("agua", R.string.scene_water),
    Wind("viento", R.string.scene_wind),
    Earth("tierra", R.string.scene_earth),
    Pack("manada", R.string.scene_pack)
}

/** Lo que va detrás en la pantalla de entrada */
sealed interface LoadingBackground {
    data class Animated(val scene: LoadingScene) : LoadingBackground
    data class Own(val file: File) : LoadingBackground

    companion object {
        /** Lo que toca ahora; null si escogió un dibujo de los chicos */
        fun toShow(context: Context): LoadingBackground? {
            val chosen = LoadingAnimation.chosen()
            val own = if (chosen == LoadingAnimation.Own) OwnLoading.file(context) else null
            return when {
                own != null -> Own(own)
                chosen == LoadingAnimation.Mix || chosen == LoadingAnimation.Own -> Animated(LoadingStyle.saved().mix.random())
                else -> chosen.scene?.let(::Animated)
            }
        }
    }
}

/** Dibujo quieto de la escena: sale al escoger, y mientras empieza el video */
@Composable
fun ScenePicture(scene: LoadingScene, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val picture = remember(scene) {
        runCatching { context.assets.open("escenas/${scene.file}.webp").use(BitmapFactory::decodeStream)?.asImageBitmap() }.getOrNull()
    } ?: return
    Image(bitmap = picture, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
}

/** Pantalla completa: la escena, la ventanita de "Cargando" y una reflexión que va cambiando */
@Composable
fun SceneLoadingScreen(
    back: LoadingBackground,
    style: LoadingStyle,
    details: List<String>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phrases = style.phrases.ifEmpty { stringArrayResource(R.array.loading_reflections).toList() }
    var phrase by remember { mutableIntStateOf(Random.nextInt(phrases.size)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(7000)
            phrase = (phrase + 1) % phrases.size
        }
    }
    Box(modifier.fillMaxSize().background(Color(0xFF12062E))) {
        when (back) {
            is LoadingBackground.Animated -> {
                ScenePicture(back.scene, Modifier.fillMaxSize())
                VideoPlayer(videoUri = Uri.parse("asset:///escenas/${back.scene.file}.mp4"), modifier = Modifier.fillMaxSize())
            }
            is LoadingBackground.Own ->
                if (back.file.extension == "video") VideoPlayer(videoUri = Uri.fromFile(back.file), modifier = Modifier.fillMaxSize())
                else AsyncImage(model = back.file, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        val title = style.title.ifBlank { if (back is LoadingBackground.Animated) stringResource(back.scene.nameRes) else BuildKeys.LAUNCHER_NAME }
        if (style.window) LoadingWindow(title, style.color, details, Modifier.align(Alignment.TopStart).padding(start = 28.dp, top = 22.dp))
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)) {
            Icon(painterResource(R.drawable.ic_close), stringResource(R.string.generic_close), tint = Color.White)
        }
        if (style.reflections) Crossfade(targetState = phrase % phrases.size, label = "Reflection", modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 32.dp, vertical = 20.dp)) { index ->
            Text(
                text = phrases[index],
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    shadow = Shadow(Color.Black, Offset(0f, 2f), 12f)
                )
            )
        }
    }
}

/** Ventana de computadora antigua, un poco ladeada */
@Composable
private fun LoadingWindow(title: String, color: Int?, details: List<String>, modifier: Modifier = Modifier) {
    val turn by rememberInfiniteTransition(label = "LoadingWindow").animateFloat(
        initialValue = 0f, targetValue = 1f, animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "LoadingWindowBar"
    )
    val ink = Color(0xFF17242C)
    Column(modifier.rotate(-1.5f).widthIn(max = 270.dp).shadow(12.dp).background(Color(0xFFDFE7EC)).border(2.dp, Color.White)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Brush.horizontalGradient(if (color == null) listOf(Color(0xFFC2483A), Color(0xFFE8943A)) else listOf(Color(color), lerp(Color(color), Color.White, 0.3f)))).padding(horizontal = 10.dp, vertical = 4.dp)
        ) { Text(BuildKeys.LAUNCHER_NAME, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.scene_loading), color = ink, fontSize = 12.sp)
            Text(
                text = title.uppercase(), color = ink, textAlign = TextAlign.Center,
                style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Black, shadow = Shadow(Color(0xFFF0A56A), Offset(4f, 4f), 0.1f))
            )
            //No se sabe cuánto falta, así que los cuadros pasan en vez de fingir un porcentaje
            Canvas(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(14.dp).background(ink)) {
                val step = size.width / 18f
                for (i in 0 until 18) if (((i - (turn * 18).toInt() + 18) % 18) < 6) {
                    drawRect(if (color == null) Color(0xFFFF9A4A) else lerp(Color(color), Color.White, 0.4f), Offset(i * step + step * 0.12f, size.height * 0.2f), Size(step * 0.76f, size.height * 0.6f))
                }
            }
            details.forEach { Text(it, color = ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}
