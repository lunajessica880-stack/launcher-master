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

import android.view.KeyEvent
import android.view.MotionEvent
import com.movtery.zalithlauncher.ui.control.gamepad.PadInfo
import com.movtery.zalithlauncher.ui.control.gamepad.autoRemapper
import com.movtery.zalithlauncher.ui.control.gamepad.padKeyCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PadTest {
    private val face = setOf(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y)
    private val left = setOf(MotionEvent.AXIS_X, MotionEvent.AXIS_Y)
    private val z = setOf(MotionEvent.AXIS_Z, MotionEvent.AXIS_RZ)
    private val rx = setOf(MotionEvent.AXIS_RX, MotionEvent.AXIS_RY)

    @Test
    fun usualPadsNeedNoSetup() {
        assertEquals(emptyMap<Int, Int>(), autoRemapper(PadInfo(face, left + z + MotionEvent.AXIS_LTRIGGER + MotionEvent.AXIS_RTRIGGER))!!.motionMapping)
        val bluetooth = autoRemapper(PadInfo(face, left + z + MotionEvent.AXIS_GAS + MotionEvent.AXIS_BRAKE))!!.motionMapping
        assertEquals(mapOf(MotionEvent.AXIS_BRAKE to MotionEvent.AXIS_LTRIGGER, MotionEvent.AXIS_GAS to MotionEvent.AXIS_RTRIGGER), bluetooth)
        val other = autoRemapper(PadInfo(face, left + rx))!!.motionMapping
        assertEquals(mapOf(MotionEvent.AXIS_RX to MotionEvent.AXIS_Z, MotionEvent.AXIS_RY to MotionEvent.AXIS_RZ), other)
    }

    @Test
    fun buttonsOnlyPadsWork() {
        assertNotNull(autoRemapper(PadInfo(face + KeyEvent.KEYCODE_DPAD_UP, emptySet())))
        val keys = autoRemapper(PadInfo(face + KeyEvent.KEYCODE_BACK + KeyEvent.KEYCODE_MENU, left + z))!!.keyMapping
        assertEquals(mapOf(KeyEvent.KEYCODE_BACK to KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_MENU to KeyEvent.KEYCODE_BUTTON_START), keys)
    }

    @Test
    fun namelessDpadIsRecognized() {
        assertEquals(KeyEvent.KEYCODE_DPAD_LEFT, padKeyCode(KeyEvent.KEYCODE_UNKNOWN, 546))
        assertEquals(KeyEvent.KEYCODE_BUTTON_A, padKeyCode(KeyEvent.KEYCODE_BUTTON_A, 304))
        assertEquals(KeyEvent.KEYCODE_UNKNOWN, padKeyCode(KeyEvent.KEYCODE_UNKNOWN, 999))
    }

    @Test
    fun unclearPadsAskThePerson() {
        assertNull(autoRemapper(PadInfo(setOf(KeyEvent.KEYCODE_BUTTON_1, KeyEvent.KEYCODE_BUTTON_2), left + z)))
        assertNull(autoRemapper(PadInfo(face, left + z + rx)))
    }

    @Test
    fun sticksAreJudgedAtRest() {
        assertEquals(StickHealth.Good, stickHealth(0.03f))
        assertEquals(StickHealth.Loose, stickHealth(0.15f))
        assertEquals(StickHealth.Drifting, stickHealth(0.4f))
    }
}
