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

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.theme.ColorThemeType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

//Esquinas cortadas, como un panel de videojuego
private val ButtonShape = CutCornerShape(8.dp)
val MasterCardShape = CutCornerShape(topStart = 14.dp, topEnd = 8.dp, bottomEnd = 14.dp, bottomStart = 8.dp)
private val DeepNight = Color(0xFF030818)

/** Color neón del tema, sin aclarar: el que eligió la persona */
@Composable
fun masterNeon(): Color =
    if (LauncherSettings.launcherColorTheme.state == ColorThemeType.CUSTOM) Color(LauncherSettings.launcherCustomColor.state)
    else MaterialTheme.colorScheme.primary

/** Fondo de botones: el neón oscurecido, para que el texto blanco siempre se lea */
@Composable
fun masterBrush(): Brush {
    val neon = masterNeon()
    val extra = neon.luminance() * 0.35f
    return Brush.verticalGradient(listOf(lerp(neon, DeepNight, 0.30f + extra), lerp(neon, DeepNight, 0.62f + extra / 2)))
}

/** Tarjeta oscura translúcida con borde luminoso */
@Composable
fun MasterCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val neon = masterNeon()
    val panel = if (scheme.surface.luminance() < 0.5f) lerp(DeepNight, neon, 0.08f) else scheme.surfaceContainerLow
    Column(
        modifier = modifier
            .neon(neon, MasterCardShape)
            .clip(MasterCardShape)
            .background(panel.copy(alpha = 0.88f))
            .border(1.5.dp, neon, MasterCardShape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(14.dp),
        content = content
    )
}

/** Botón con degradado y halo de luz */
@Composable
fun MasterButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val neon = masterNeon()
    Row(
        modifier = modifier
            .neon(neon, ButtonShape)
            .clip(ButtonShape)
            .background(masterBrush())
            .border(2.dp, lerp(neon, Color.White, 0.45f), ButtonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        content = content
    )
}

/** Halo de neón: trazos anchos y transparentes, sin desenfoque, para no gastar GPU */
fun Modifier.neon(color: Color, shape: Shape): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val strokes = listOf(9.dp to 0.08f, 6.dp to 0.12f, 3.5.dp to 0.20f).map { (width, alpha) -> Stroke(width.toPx()) to alpha }
    onDrawBehind {
        strokes.forEach { (stroke, alpha) -> drawOutline(outline, color, alpha = alpha, style = stroke) }
    }
}

/** Corona original de Launcher Master */
@Composable
fun MasterCrown(modifier: Modifier = Modifier, color: Color = Color(0xFFFFCF3F)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val crown = Path().apply {
            moveTo(w * 0.14f, h * 0.76f)
            lineTo(w * 0.04f, h * 0.30f)
            lineTo(w * 0.29f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.71f, h * 0.50f)
            lineTo(w * 0.96f, h * 0.30f)
            lineTo(w * 0.86f, h * 0.76f)
            close()
        }
        drawPath(crown, Brush.verticalGradient(listOf(lerp(color, Color.White, 0.45f), color)))
        drawRect(lerp(color, Color.Black, 0.15f), Offset(w * 0.14f, h * 0.82f), Size(w * 0.72f, h * 0.12f))
        listOf(0.04f to 0.28f, 0.50f to 0.09f, 0.96f to 0.28f).forEach { (x, y) ->
            drawCircle(lerp(color, Color.White, 0.6f), h * 0.07f, Offset(w * x, h * y))
        }
    }
}

data class MasterMenuItem(
    val icon: Painter,
    val text: String,
    val selected: Boolean,
    val onClick: () -> Unit
)

/** Menú de lado. En la pantalla de inicio muestra los nombres; en las demás, solo los íconos */
@Composable
fun MasterSideMenu(
    items: List<MasterMenuItem>,
    expanded: Boolean,
    modifier: Modifier = Modifier
) {
    val width by animateDpAsState(if (expanded) 148.dp else 64.dp, label = "MasterMenuWidth")
    val scheme = MaterialTheme.colorScheme
    val neon = masterNeon()

    Column(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .background(scheme.surfaceContainerLowest.copy(alpha = 0.72f))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val content by animateColorAsState(
                if (item.selected) Color.White else scheme.onSurface,
                label = "MasterMenuContent"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (item.selected) Modifier.neon(neon, ButtonShape) else Modifier)
                    .clip(ButtonShape)
                    .then(
                        if (item.selected) Modifier.background(masterBrush())
                        else Modifier.background(scheme.surfaceContainerHigh.copy(alpha = 0.75f))
                    )
                    .border(
                        if (item.selected) 2.dp else 1.dp,
                        if (item.selected) lerp(neon, Color.White, 0.45f) else neon.copy(alpha = 0.35f),
                        ButtonShape
                    )
                    .semantics { selected = item.selected }
                    .clickable(role = Role.Tab, onClick = item.onClick)
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    modifier = Modifier.size(22.dp),
                    painter = item.icon,
                    contentDescription = if (expanded) null else item.text,
                    tint = content
                )
                if (expanded) {
                    Text(
                        text = item.text,
                        color = content,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Paisaje de bloques original, dibujado con los colores del tema.
 * Se usa cuando la persona no ha puesto su propio fondo.
 */
@Composable
fun VoxelScenery(
    modifier: Modifier = Modifier,
    seed: Int = 1,
    columns: Int = 20
) {
    val scheme = MaterialTheme.colorScheme
    val primary = scheme.primary
    val tertiary = scheme.tertiary

    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val u = w / columns
            var r = (seed * 7919L + 13L)
            fun rnd(): Float {
                r = (r * 16807L) % 2147483647L
                return r / 2147483647f
            }

            val night = Color(0xFF07111F)
            val sky = Brush.verticalGradient(
                0f to lerp(night, primary, 0.30f),
                0.6f to lerp(night, primary, 0.72f),
                1f to lerp(primary, Color.White, 0.35f)
            )
            val clouds = List(4) { Offset(rnd() * w * 0.85f, h * (0.06f + rnd() * 0.28f)) }

            class Layer(val path: Path, val tops: FloatArray, val base: Color, val top: Color, val trees: Boolean)

            val layers = listOf(0.56f to 0.52f, 0.68f to 0.72f, 0.82f to 0.86f).mapIndexed { index, (level, dark) ->
                var y = h * level
                val tops = FloatArray(columns) {
                    y += (floor(rnd() * 3f) - 1f) * u * 0.6f
                    y = y.coerceIn(h * (level - 0.10f), h * (level + 0.06f))
                    y
                }
                val path = Path().apply {
                    moveTo(0f, h)
                    tops.forEachIndexed { i, top ->
                        lineTo(i * u, top)
                        lineTo((i + 1) * u, top)
                    }
                    lineTo(w, h)
                    close()
                }
                Layer(
                    path = path,
                    tops = tops,
                    base = lerp(primary, night, dark),
                    top = lerp(lerp(primary, tertiary, 0.4f), night, dark - 0.35f),
                    trees = index == 2
                )
            }

            onDrawBehind {
                drawRect(sky)
                drawRect(
                    color = Color(0xFFFFF6D8),
                    topLeft = Offset(w * 0.70f, h * 0.12f),
                    size = Size(u * 1.8f, u * 1.8f)
                )
                clouds.forEach { c ->
                    drawRect(Color.White.copy(alpha = 0.30f), c, Size(u * 2.4f, u * 0.5f))
                    drawRect(Color.White.copy(alpha = 0.30f), c + Offset(-u * 0.8f, u * 0.5f), Size(u * 4f, u * 0.5f))
                }
                layers.forEach { layer ->
                    drawPath(layer.path, layer.base)
                    layer.tops.forEachIndexed { i, top ->
                        drawRect(layer.top, Offset(i * u, top), Size(u + 1f, u * 0.25f))
                        if (layer.trees && (i % 7 == 2)) {
                            drawRect(lerp(Color(0xFF4A2C22), night, 0.3f), Offset(i * u + u * 0.35f, top - u * 1.6f), Size(u * 0.35f, u * 1.6f))
                            drawRect(lerp(layer.top, night, 0.25f), Offset(i * u - u * 0.5f, top - u * 3f), Size(u * 2f, u * 1.6f))
                            drawRect(layer.top, Offset(i * u - u * 0.5f, top - u * 3f), Size(u, u * 0.7f))
                        }
                    }
                }
            }
        }
    )
}

/** Cubo que gira, para la pantalla de carga */
@Composable
fun MasterLoadingCube(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "MasterCube")
    val turn by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI / 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "MasterCubeTurn"
    )
    val top = lerp(scheme.primary, Color.White, 0.55f)
    val side = scheme.primary
    val ring = scheme.tertiary

    Canvas(modifier = modifier) {
        val c = center
        val s = size.minDimension * 0.27f
        val tilt = 0.5f
        val lift = s * 1.15f

        drawOval(
            color = ring.copy(alpha = 0.55f),
            topLeft = Offset(c.x - s * 1.7f, c.y + lift * 0.35f),
            size = Size(s * 3.4f, s * 1.7f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )

        val corners = List(4) { i ->
            val a = turn + i * (PI / 2).toFloat()
            Offset(c.x + cos(a) * s * 1.2f, c.y + sin(a) * s * 1.2f * tilt)
        }
        fun quad(a: Offset, b: Offset, d: Offset, e: Offset) = Path().apply {
            moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(d.x, d.y); lineTo(e.x, e.y); close()
        }
        val up = Offset(0f, -lift / 2)
        val down = Offset(0f, lift / 2)
        for (i in 0..3) {
            val a = corners[i]
            val b = corners[(i + 1) % 4]
            //Solo se ven las caras que miran hacia la persona
            if ((a.y + b.y) / 2 > c.y) {
                val light = ((c.x - (a.x + b.x) / 2) / (s * 1.2f)).coerceIn(-1f, 1f)
                drawPath(
                    quad(a + up, b + up, b + down, a + down),
                    lerp(side, Color.Black, 0.35f - light * 0.25f)
                )
            }
        }
        drawPath(quad(corners[0] + up, corners[1] + up, corners[2] + up, corners[3] + up), top)
    }
}
