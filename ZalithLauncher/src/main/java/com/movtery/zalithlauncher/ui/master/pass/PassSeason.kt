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

import com.movtery.zalithlauncher.R

/** Premios de la Temporada 1, Episodio 1. Todo es gratis y nada caduca */
sealed interface PassReward {
    val nameRes: Int

    data class Title(override val nameRes: Int, val id: String) : PassReward
    data class Theme(override val nameRes: Int, val color: Int) : PassReward
    data class Skin(override val nameRes: Int, val asset: String) : PassReward
}

enum class PassMission(val textRes: Int, val xp: Int) {
    INSTALL_VERSION(R.string.pass_mission_version, 80),
    ADD_ACCOUNT(R.string.pass_mission_account, 60),
    CREATE_WORLD(R.string.pass_mission_world, 100),
    ADD_MOD(R.string.pass_mission_mod, 100),
    PLAY_ONCE(R.string.pass_mission_play, 80)
}

/** Cuentas del pase, sin nada de Android para poder probarlas */
object PassRules {
    const val XP_PER_LEVEL = 100
    const val DAILY_OPEN_XP = 20
    /** 1 XP por minuto jugado, con tope diario para que no haga falta jugar de más */
    const val DAILY_PLAY_XP_CAP = 60

    fun level(xp: Int, maxLevel: Int): Int = (xp / XP_PER_LEVEL + 1).coerceIn(1, maxLevel)

    fun progress(xp: Int, maxLevel: Int): Float =
        if (level(xp, maxLevel) >= maxLevel) 1f else (xp % XP_PER_LEVEL) / XP_PER_LEVEL.toFloat()

    /** XP que falta dar por lo jugado hoy */
    fun playXpToGive(secondsToday: Long, alreadyGiven: Int): Int =
        ((secondsToday / 60).coerceAtMost(DAILY_PLAY_XP_CAP.toLong()).toInt() - alreadyGiven).coerceAtLeast(0)
}

val seasonRewards: List<PassReward> = listOf(
    PassReward.Title(R.string.pass_title_rookie, "rookie"),
    PassReward.Theme(R.string.pass_theme_coral, 0xFFFF6F61.toInt()),
    PassReward.Skin(R.string.pass_skin_fox, "zorro_cobre"),
    PassReward.Title(R.string.pass_title_miner, "miner"),
    PassReward.Theme(R.string.pass_theme_emerald, 0xFF12B886.toInt()),
    PassReward.Skin(R.string.pass_skin_diver, "buzo_arrecife"),
    PassReward.Title(R.string.pass_title_builder, "builder"),
    PassReward.Theme(R.string.pass_theme_ice, 0xFF9BE7FF.toInt()),
    PassReward.Skin(R.string.pass_skin_forest, "centinela_bosque"),
    PassReward.Title(R.string.pass_title_explorer, "explorer"),
    PassReward.Theme(R.string.pass_theme_copper, 0xFFC8743A.toInt()),
    PassReward.Title(R.string.pass_title_wanderer, "wanderer"),
    PassReward.Skin(R.string.pass_skin_night, "viajera_noche"),
    PassReward.Theme(R.string.pass_theme_amethyst, 0xFFA66BFF.toInt()),
    PassReward.Title(R.string.pass_title_hero, "hero"),
    PassReward.Theme(R.string.pass_theme_ruby, 0xFFE0243F.toInt()),
    PassReward.Skin(R.string.pass_skin_lava, "guardian_lava"),
    PassReward.Title(R.string.pass_title_legend, "legend"),
    PassReward.Theme(R.string.pass_theme_midnight, 0xFF3D5AFE.toInt()),
    PassReward.Skin(R.string.pass_skin_cube, "maestro_cubo")
)
