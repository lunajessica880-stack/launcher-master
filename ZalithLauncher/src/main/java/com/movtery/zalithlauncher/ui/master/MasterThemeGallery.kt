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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.movtery.zalithlauncher.R

private const val ALL = -1
private const val FAVORITES = -2
private val TileShape = CutCornerShape(6.dp)

/** Galería de temas: buscador, categorías, favoritos y tres filas que se deslizan de lado */
@Composable
fun MasterThemeGallery(modifier: Modifier = Modifier, onCreate: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { ThemeCatalog.load(context) }
    val scheme = MaterialTheme.colorScheme
    val themes = ThemeCatalog.themes
    val active = ThemeCatalog.active()
    val favorites = ThemeCatalog.favorites
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(ALL) }
    val shown = remember(themes, query, filter, favorites) {
        themes.search(query, filter.takeIf { it >= 0 }, favorites.takeIf { filter == FAVORITES })
    }
    val grid = rememberLazyGridState()
    LaunchedEffect(query, filter) { grid.scrollToItem(0) }

    MasterCard(modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MasterCrown(Modifier.size(width = 30.dp, height = 24.dp))
            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.themes_title, themes.size),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = scheme.onSurface,
                maxLines = 1
            )
            OutlinedTextField(
                modifier = Modifier.width(220.dp),
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                shape = TileShape,
                placeholder = { Text(stringResource(R.string.themes_search), maxLines = 1) },
                trailingIcon = { Icon(painterResource(R.drawable.ic_search), null) }
            )
            MasterButton(onClick = onCreate) {
                Icon(
                    modifier = Modifier.size(20.dp),
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    tint = Color.White
                )
                Text(stringResource(R.string.themes_create), color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }

        LazyRow(
            modifier = Modifier.padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { FilterItem(stringResource(R.string.themes_all), filter == ALL) { filter = ALL } }
            item { FilterItem(stringResource(R.string.themes_favorites), filter == FAVORITES) { filter = FAVORITES } }
            items(themeCategories.size) { index ->
                FilterItem(stringResource(themeCategories[index]), filter == index) { filter = index }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(266.dp)) {
            if (shown.isEmpty() && themes.isNotEmpty()) {
                Text(
                    modifier = Modifier.align(Alignment.Center),
                    text = stringResource(if (filter == FAVORITES) R.string.themes_no_favorites else R.string.themes_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            } else {
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(3),
                    state = grid,
                    modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(shown, key = { it.id }) { theme ->
                        ThemeTile(
                            theme = theme,
                            active = theme.id == active?.id,
                            favorite = theme.id in favorites
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterItem(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, shape = TileShape, label = { Text(text, maxLines = 1) })
}

@Composable
private fun ThemeTile(theme: ThemeArt, active: Boolean, favorite: Boolean) {
    val color = Color(theme.color)
    Box(
        modifier = Modifier
            .width(134.dp)
            .fillMaxHeight()
            .clip(TileShape)
            .background(color.copy(alpha = 0.25f))
            .border(if (active) 3.dp else 1.dp, if (active) Color.White else color, TileShape)
            .semantics { selected = active }
            .clickable(role = Role.Button) { ThemeCatalog.use(theme) }
    ) {
        AsyncImage(
            modifier = Modifier.matchParentSize(),
            model = theme.image,
            contentDescription = null,
            contentScale = ContentScale.Crop
        )
        Text(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6030818))))
                .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            text = theme.name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (favorite) {
            Icon(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(16.dp),
                painter = painterResource(R.drawable.ic_favorite_filled),
                contentDescription = stringResource(R.string.themes_favorites),
                tint = Color(0xFFFF4D6D)
            )
        }
    }
}

/** Corazón para guardar el tema que tienes puesto */
@Composable
fun FavoriteThemeButton(theme: ThemeArt) {
    val favorite = theme.id in ThemeCatalog.favorites
    IconButton(onClick = { ThemeCatalog.toggleFavorite(theme) }) {
        Icon(
            painter = painterResource(if (favorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_outlined),
            contentDescription = stringResource(if (favorite) R.string.themes_favorite_remove else R.string.themes_favorite_add),
            tint = Color(0xFFFF4D6D)
        )
    }
}
