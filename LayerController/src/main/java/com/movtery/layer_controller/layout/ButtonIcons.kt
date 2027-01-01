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


package com.movtery.layer_controller.layout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.floor

/**
 * Dibujos para los botones, hechos para Launcher Master. Un botón los usa si su texto empieza con ":nombre:",
 * por ejemplo ":atacar: Atacar". Lo que siga se escribe abajo del dibujo.
 */
object ButtonIcons {
    private val pattern = Regex("^:([a-z_]+):\\s*(.*)$", RegexOption.DOT_MATCHES_ALL)

    /** @return el dibujo y su letrero, o null si es un texto normal */
    fun parse(text: String): Pair<List<String>, String>? {
        val match = pattern.find(text) ?: return null
        return icons[match.groupValues[1]]?.let { it to match.groupValues[2].trim() }
    }

    /** # es el color del botón y + el mismo más suave */
    private val icons = mapOf(
        "atacar" to listOf(
            "..........+##",
            ".........+##+",
            "........+##+.",
            ".......+##+..",
            "......+##+...",
            ".....+##+....",
            ".#..+##+.....",
            ".##+##+......",
            "..###+.......",
            "...###.......",
            "..#+.##......",
            ".#+...#......",
            "#+...........",
        ),
        "usar" to listOf(
            ".......++....",
            "......+......",
            ".....+.......",
            "..###+###....",
            ".##+#####+#..",
            "##+#######+..",
            "##+########..",
            "###########..",
            "###########..",
            ".#########...",
            ".#########...",
            "..#######....",
            "...##.##.....",
        ),
        "saltar" to listOf(
            "......#......",
            ".....###.....",
            "....#####....",
            "...#######...",
            "..#########..",
            ".###########.",
            "....#####....",
            "....#####....",
            "....#####....",
            "....#####....",
            ".............",
            ".+++++++++++.",
            ".............",
        ),
        "agacharse" to listOf(
            ".............",
            ".+++++++++++.",
            ".............",
            "....#####....",
            "....#####....",
            "....#####....",
            "....#####....",
            ".###########.",
            "..#########..",
            "...#######...",
            "....#####....",
            ".....###.....",
            "......#......",
        ),
        "correr" to listOf(
            ".......####..",
            "......####...",
            ".....####....",
            "....####.....",
            "...#######...",
            "..#######....",
            ".....###.....",
            "....###......",
            "...###.......",
            "..###........",
            ".##+.........",
            ".#+..........",
            ".............",
        ),
        "inventario" to listOf(
            ".............",
            ".###########.",
            "#+++++++++++#",
            "#+++++++++++#",
            "#+++++++++++#",
            "#####+++#####",
            "#+++#+++#+++#",
            "#++++###++++#",
            "#+++++++++++#",
            "#+++++++++++#",
            "#+++++++++++#",
            ".###########.",
            ".............",
        ),
        "chat" to listOf(
            ".............",
            ".###########.",
            "#############",
            "##.........##",
            "#############",
            "##......#####",
            "#############",
            "#############",
            ".###########.",
            "..###........",
            "..##.........",
            "..#..........",
            ".............",
        ),
        "pausa" to listOf(
            ".............",
            ".............",
            "..###...###..",
            "..###...###..",
            "..###...###..",
            "..###...###..",
            "..###...###..",
            "..###...###..",
            "..###...###..",
            "..###...###..",
            "..###...###..",
            ".............",
            ".............",
        ),
        "camara" to listOf(
            ".............",
            "....#####....",
            "...#######...",
            "#############",
            "#############",
            "####+++++####",
            "###++...++###",
            "###+.....+###",
            "###++...++###",
            "####+++++####",
            "#############",
            ".###########.",
            ".............",
        ),
        "jugadores" to listOf(
            ".............",
            "....###......",
            "...#####.++..",
            "...#####.+++.",
            "...#####.+++.",
            "....###..++..",
            "..#######....",
            ".#########++.",
            ".#########+++",
            ".#########+++",
            ".#########+++",
            ".............",
            ".............",
        ),
        "teclado" to listOf(
            ".............",
            ".............",
            "#############",
            "#...........#",
            "#.#.#.#.#.#.#",
            "#...........#",
            "#.#.#.#.#.#.#",
            "#...........#",
            "#..#######..#",
            "#...........#",
            "#############",
            ".............",
            ".............",
        ),
        "tirar" to listOf(
            ".....###.....",
            ".....###.....",
            ".....###.....",
            ".....###.....",
            "...#######...",
            "....#####....",
            ".....###.....",
            "......#......",
            ".............",
            "++.........++",
            "++.........++",
            "+++++++++++++",
            ".............",
        ),
        "cambiar_mano" to listOf(
            ".............",
            "........#....",
            "........##...",
            ".##########..",
            ".###########.",
            "........##...",
            "..+.....#....",
            ".++..........",
            "++++++++++++.",
            ".+++++++++++.",
            ".++..........",
            "..+..........",
            ".............",
        ),
        "ojo" to listOf(
            ".............",
            ".............",
            "....#####....",
            "..##.....##..",
            ".#...+++...#.",
            "#...+++++...#",
            "#...++.++...#",
            "#...+++++...#",
            ".#...+++...#.",
            "..##.....##..",
            "....#####....",
            ".............",
            ".............",
        ),
        "datos" to listOf(
            ".............",
            "..#########..",
            ".#.........#.",
            ".#..##.###.#.",
            ".#.........#.",
            ".#..###.##.#.",
            ".#.........#.",
            ".#..##.###.#.",
            ".#.........#.",
            "..#########..",
            ".............",
            ".............",
            ".............",
        ),
        "ajustes" to listOf(
            ".............",
            ".....+++.....",
            "..#.#####.#..",
            ".###########.",
            "..###...###..",
            ".###.....###.",
            "+###.....###+",
            ".###.....###.",
            "..###...###..",
            ".###########.",
            "..#.#####.#..",
            ".....+++.....",
            ".............",
        ),
        "personaje" to listOf(
            "....#####....",
            "...#######...",
            "...#+###+#...",
            "...#######...",
            "....#####....",
            ".............",
            "..#########..",
            ".###########.",
            ".##+#####+##.",
            ".##+#####+##.",
            ".##+#####+##.",
            ".............",
            ".............",
        ),
        "gestos" to listOf(
            ".#.........#.",
            ".##..###..##.",
            "..##.###.##..",
            "...#.###.#...",
            "...#######...",
            "....#####....",
            ".....###.....",
            ".....###.....",
            "....##.##....",
            "...##...##...",
            "..##.....##..",
            "..+.......+..",
            ".............",
        ),
    )
}

@Composable
internal fun IconWithLabel(icon: List<String>, label: String, color: Color, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Canvas(Modifier.size(side * if (label.isEmpty()) 0.66f else 0.52f)) {
                //Puntos enteros: así todos los cuadritos miden lo mismo
                val dot = floor(size.minDimension / icon.size).coerceAtLeast(1f)
                val left = floor((size.width - dot * icon.size) / 2)
                val top = floor((size.height - dot * icon.size) / 2)
                icon.forEachIndexed { y, row ->
                    row.forEachIndexed { x, c ->
                        if (c != '.') drawRect(color, Offset(left + x * dot, top + y * dot), Size(dot, dot), alpha = if (c == '#') 1f else 0.5f)
                    }
                }
            }
            if (label.isNotEmpty()) RtLText(
                text = label,
                color = color,
                //Mide según el botón, no según el tamaño de letra del teléfono, para que siempre quepa
                fontSize = with(LocalDensity.current) { (side * if (label.length > 9) 0.13f else 0.155f).toSp() },
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible
            )
        }
    }
}
