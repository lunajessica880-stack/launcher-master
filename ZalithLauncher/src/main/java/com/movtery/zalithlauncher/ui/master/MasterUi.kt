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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private val ButtonShape = RoundedCornerShape(16.dp)
val MasterCardShape = RoundedCornerShape(22.dp)

/** Degradado principal: del color del tema hacia su color terciario */
@Composable
fun masterBrush(): Brush {
    val scheme = MaterialTheme.colorScheme
    return Brush.horizontalGradient(
        listOf(scheme.primary, lerp(scheme.primary, scheme.tertiary, 0.65f))
    )
}

/** Tarjeta oscura translúcida con borde luminoso */
@Composable
fun MasterCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(MasterCardShape)
            .background(scheme.surfaceContainerLow.copy(alpha = 0.84f))
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            scheme.primary.copy(alpha = 0.75f),
                            scheme.primary.copy(alpha = 0.12f),
                            scheme.tertiary.copy(alpha = 0.45f)
                        )
                    )
                ),
                MasterCardShape
            )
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
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .glow(scheme.primary)
            .clip(ButtonShape)
            .background(masterBrush())
            .border(1.dp, Color.White.copy(alpha = 0.35f), ButtonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        content = content
    )
}

/** Halo dibujado con capas, sin desenfoque, para no gastar GPU */
private fun Modifier.glow(color: Color): Modifier = drawWithCache {
    val step = 2.5.dp.toPx()
    val radius = 16.dp.toPx()
    onDrawBehind {
        for (i in 3 downTo 1) {
            val grow = step * i
            drawRoundRect(
                color = color.copy(alpha = 0.10f),
                topLeft = Offset(-grow, -grow),
                size = Size(size.width + grow * 2, size.height + grow * 2),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius + grow)
            )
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
                if (item.selected) scheme.onPrimary else scheme.onSurface,
                label = "MasterMenuContent"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (item.selected) Modifier.glow(scheme.primary) else Modifier)
                    .clip(ButtonShape)
                    .then(
                        if (item.selected) Modifier.background(masterBrush())
                        else Modifier.background(scheme.surfaceContainerHigh.copy(alpha = 0.75f))
                    )
                    .border(
                        1.dp,
                        scheme.primary.copy(alpha = if (item.selected) 0.9f else 0.28f),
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
