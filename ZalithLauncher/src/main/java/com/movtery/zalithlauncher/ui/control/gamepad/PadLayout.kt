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


package com.movtery.zalithlauncher.ui.control.gamepad

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent

/** Lo que un control dice que tiene: sus teclas y sus ejes */
data class PadInfo(val keys: Set<Int>, val axes: Set<Int>)

private const val ASK_BY_HAND = "ask_by_hand"

private val FACE_KEYS = listOf(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y)

private val KNOWN_KEYS = FACE_KEYS + listOf(
    KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1,
    KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_BUTTON_R2, KeyEvent.KEYCODE_BUTTON_THUMBL, KeyEvent.KEYCODE_BUTTON_THUMBR,
    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
    KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_MENU
)

/**
 * Acomoda solo un control que usa los nombres normales de Android, sea original o genérico.
 * Devuelve null cuando no se puede saber qué es cada cosa; entonces la persona vincula los botones a mano.
 */
fun autoRemapper(pad: PadInfo): GamepadRemapper? {
    fun axes(vararg codes: Int) = codes.all { it in pad.axes }
    if (!pad.keys.containsAll(FACE_KEYS)) return null

    val hasTriggerAxes = MotionEvent.AXIS_LTRIGGER in pad.axes || MotionEvent.AXIS_BRAKE in pad.axes
    val z = axes(MotionEvent.AXIS_Z, MotionEvent.AXIS_RZ)
    val rx = axes(MotionEvent.AXIS_RX, MotionEvent.AXIS_RY)
    //Con los dos pares y sin gatillos aparte, unos controles usan uno para la palanca y otros al revés
    if (z && rx && !hasTriggerAxes) return null

    val motions = buildMap {
        if (!z && rx) {
            put(MotionEvent.AXIS_RX, MotionEvent.AXIS_Z)
            put(MotionEvent.AXIS_RY, MotionEvent.AXIS_RZ)
        }
        if (MotionEvent.AXIS_LTRIGGER !in pad.axes && MotionEvent.AXIS_BRAKE in pad.axes) put(MotionEvent.AXIS_BRAKE, MotionEvent.AXIS_LTRIGGER)
        if (MotionEvent.AXIS_RTRIGGER !in pad.axes && MotionEvent.AXIS_GAS in pad.axes) put(MotionEvent.AXIS_GAS, MotionEvent.AXIS_RTRIGGER)
    }
    //Algunos genéricos mandan Atrás y Menú en lugar de Select y Start
    val keys = buildMap {
        if (KeyEvent.KEYCODE_BUTTON_SELECT !in pad.keys && KeyEvent.KEYCODE_BACK in pad.keys) put(KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_BUTTON_SELECT)
        if (KeyEvent.KEYCODE_BUTTON_START !in pad.keys && KeyEvent.KEYCODE_MENU in pad.keys) put(KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BUTTON_START)
    }
    return GamepadRemapper(motions, keys)
}

fun InputDevice.padInfo(): PadInfo {
    val present = hasKeys(*KNOWN_KEYS.toIntArray())
    return PadInfo(KNOWN_KEYS.filterIndexed { index, _ -> present[index] }.toSet(), motionRanges.map { it.axis }.toSet())
}

/** Lo que la persona vinculó a mano, o null */
fun savedRemapper(deviceName: String): GamepadRemapper? =
    remapperMMKV().decodeParcelable(deviceName, GamepadRemapper::class.java)?.takeIf { !it.isOldVersion() }

/** El acomodo automático, salvo que la persona haya pedido vincular todo a mano */
fun InputDevice.autoRemapper(): GamepadRemapper? = if (remapperMMKV().decodeBool(ASK_BY_HAND, false)) null else autoRemapper(padInfo())

/** Borra lo vinculado; la próxima vez el juego pregunta botón por botón */
fun resetRemappers() {
    remapperMMKV().run {
        clearAll()
        encode(ASK_BY_HAND, true)
    }
}
