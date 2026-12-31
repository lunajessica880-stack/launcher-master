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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.ui.theme.ColorThemeType
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class ThemeArt(val id: Int, val category: Int, val color: Int, val name: String) {
    val image: String get() = "file:///android_asset/temas/%03d.webp".format(java.util.Locale.ROOT, id)
    val searchText: String = normalize(name)
}

/** Nombres de categoría, en el mismo orden que la lista de temas */
val themeCategories = listOf(
    R.string.themes_cat_anime, R.string.themes_cat_gaming, R.string.themes_cat_blocks, R.string.themes_cat_terror,
    R.string.themes_cat_fantasy, R.string.themes_cat_scifi, R.string.themes_cat_sky, R.string.themes_cat_neon,
    R.string.themes_cat_nature, R.string.themes_cat_sea
)

private fun normalize(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

/** Línea de la lista: id;categoría;color;nombre */
internal fun parseTheme(line: String): ThemeArt? {
    val parts = line.split(';', limit = 4)
    if (parts.size != 4) return null
    val id = parts[0].toIntOrNull() ?: return null
    val category = parts[1].toIntOrNull() ?: return null
    val color = parts[2].toIntOrNull(16) ?: return null
    return ThemeArt(id, category, color or (0xFF shl 24), parts[3].trim())
}

internal fun List<ThemeArt>.search(query: String, category: Int?, favorites: Set<Int>?): List<ThemeArt> {
    val words = normalize(query).split(' ').filter { it.isNotBlank() }
    return filter { theme ->
        (category == null || theme.category == category) &&
                (favorites == null || theme.id in favorites) &&
                words.all { it in theme.searchText }
    }
}

/** Los temas con dibujo de Launcher Master, el elegido y los favoritos */
object ThemeCatalog {
    private const val SELECTED = "master_theme_art"
    private const val FAVORITES = "master_theme_favorites"

    var themes by mutableStateOf<List<ThemeArt>>(emptyList())
        private set
    var selectedId by mutableStateOf(launcherMMKV().getInt(SELECTED, 0))
        private set
    var favorites by mutableStateOf(
        launcherMMKV().getString(FAVORITES, "").orEmpty().split(',').mapNotNull { it.toIntOrNull() }.toSet()
    )
        private set

    suspend fun load(context: Context) {
        if (themes.isNotEmpty()) return
        themes = withContext(Dispatchers.IO) {
            context.assets.open("temas/lista.txt").bufferedReader().useLines { lines -> lines.mapNotNull(::parseTheme).toList() }
        }
    }

    fun use(theme: ThemeArt) {
        selectedId = theme.id
        launcherMMKV().putInt(SELECTED, theme.id)
        saveColor(theme.color)
    }

    fun toggleFavorite(theme: ThemeArt) {
        favorites = if (theme.id in favorites) favorites - theme.id else favorites + theme.id
        launcherMMKV().putString(FAVORITES, favorites.joinToString(","))
    }

    fun export(): JSONObject = JSONObject()
        .put("theme", selectedId)
        .put("color", launcherMMKV().getInt(LauncherSettings.launcherCustomColor.key, LauncherSettings.launcherCustomColor.defaultValue))
        .put("favorites", favorites.joinToString(","))

    fun import(saved: JSONObject) {
        favorites = favorites + saved.optString("favorites").split(',').mapNotNull { it.toIntOrNull() }
        launcherMMKV().putString(FAVORITES, favorites.joinToString(","))
        val theme = themes.find { it.id == saved.optInt("theme", -1) }
        if (theme != null && theme.color == saved.optInt("color")) use(theme)
        else if (saved.has("color")) saveColor(saved.optInt("color"))
    }

    /** Tema puesto ahora. Si cambiaste el color en el estudio, ya no es uno de la lista */
    @Composable
    fun active(): ThemeArt? {
        if (LauncherSettings.launcherColorTheme.state != ColorThemeType.CUSTOM) return null
        val color = LauncherSettings.launcherCustomColor.state
        return themes.find { it.id == selectedId && it.color == color }
    }
}
