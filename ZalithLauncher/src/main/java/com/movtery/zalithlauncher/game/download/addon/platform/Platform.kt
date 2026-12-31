/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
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

package com.movtery.zalithlauncher.game.download.addon.platform

import android.os.Parcelable
import com.movtery.zalithlauncher.BuildKeys
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 可用的资源搜索平台
 */
@Serializable
@Parcelize
enum class Platform(val displayName: String): Parcelable {
    @SerialName("CURSEFORGE")
    CURSEFORGE("CurseForge"),
    @SerialName("MODRINTH")
    MODRINTH("Modrinth")
}

/**
 * CurseForge solo responde si la app tiene su propia clave; sin ella contesta con un error 403.
 * La clave se pone al compilar, con la variable CURSEFORGE_API_KEY.
 */
val isCurseForgeAvailable: Boolean = BuildKeys.CURSEFORGE_API.isNotBlank()

/** Plataformas en las que esta versión de la app puede buscar */
val searchablePlatforms: List<Platform> =
    Platform.entries.filter { it != Platform.CURSEFORGE || isCurseForgeAvailable }

/** Cambia a Modrinth cuando la plataforma guardada no se puede usar */
fun Platform.orSearchable(): Platform = if (this in searchablePlatforms) this else Platform.MODRINTH
