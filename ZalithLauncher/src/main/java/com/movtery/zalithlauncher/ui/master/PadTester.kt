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

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Window
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.control.gamepad.GamepadRemapper
import com.movtery.zalithlauncher.ui.control.gamepad.autoRemapper
import com.movtery.zalithlauncher.ui.control.gamepad.hatSide
import com.movtery.zalithlauncher.ui.control.gamepad.isGamepadDevice
import com.movtery.zalithlauncher.ui.control.gamepad.isGamepadEvent
import com.movtery.zalithlauncher.ui.control.gamepad.isGamepadKeyEvent
import com.movtery.zalithlauncher.ui.control.gamepad.padKeyCode
import com.movtery.zalithlauncher.ui.control.gamepad.savedRemapper
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Cada parte del control que se revisa. [target] es el botón o eje del juego; [side] es hacia dónde, en la cruceta */
enum class PadPart(val label: String, val target: Int, val side: Float = 0f) {
    A("A", KeyEvent.KEYCODE_BUTTON_A), B("B", KeyEvent.KEYCODE_BUTTON_B), X("X", KeyEvent.KEYCODE_BUTTON_X), Y("Y", KeyEvent.KEYCODE_BUTTON_Y),
    L1("L1 / LB", KeyEvent.KEYCODE_BUTTON_L1), R1("R1 / RB", KeyEvent.KEYCODE_BUTTON_R1),
    L2("L2 / LT", MotionEvent.AXIS_LTRIGGER), R2("R2 / RT", MotionEvent.AXIS_RTRIGGER),
    L3("L3", KeyEvent.KEYCODE_BUTTON_THUMBL), R3("R3", KeyEvent.KEYCODE_BUTTON_THUMBR),
    Select("Select", KeyEvent.KEYCODE_BUTTON_SELECT), Start("Start", KeyEvent.KEYCODE_BUTTON_START),
    Up("↑", MotionEvent.AXIS_HAT_Y, -1f), Down("↓", MotionEvent.AXIS_HAT_Y, 1f), Left("←", MotionEvent.AXIS_HAT_X, -1f), Right("→", MotionEvent.AXIS_HAT_X, 1f);

    val isTrigger get() = target == MotionEvent.AXIS_LTRIGGER || target == MotionEvent.AXIS_RTRIGGER
}

/** En PlayStation los botones llevan figuras */
fun PadPart.labelFor(vendor: Int): String = if (vendor != SONY) label else when (this) {
    PadPart.A -> "✕"; PadPart.B -> "○"; PadPart.X -> "□"; PadPart.Y -> "△"; else -> label
}

private const val MICROSOFT = 0x045E
private const val SONY = 0x054C
private const val NINTENDO = 0x057E

/** Lo que se ve del control en este momento. [tried] son las partes que ya respondieron alguna vez. */
data class PadState(
    val pressed: Set<PadPart> = emptySet(),
    val tried: Set<PadPart> = emptySet(),
    val left: Offset = Offset.Zero,
    val right: Offset = Offset.Zero
) {
    fun with(part: PadPart, down: Boolean) = copy(pressed = if (down) pressed + part else pressed - part, tried = if (down) tried + part else tried)
}

enum class StickHealth { Good, Loose, Drifting }

/** Qué tanto se mueven las palancas sin tocarlas. El juego ya ignora el primer 10 %. */
fun stickHealth(rest: Float): StickHealth = when {
    rest < 0.1f -> StickHealth.Good
    rest < 0.2f -> StickHealth.Loose
    else -> StickHealth.Drifting
}

private fun connectedPad(): InputDevice? = InputDevice.getDeviceIds().toList().firstNotNullOfOrNull { id -> InputDevice.getDevice(id)?.takeIf { it.isGamepadDevice() } }

/** Revisa un control: si se reconoce, qué responde, y si las palancas se mueven solas */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PadTesterDialog(onDismiss: () -> Unit) {
    var device by remember { mutableStateOf(connectedPad()) }
    var state by remember { mutableStateOf(PadState()) }
    var measuring by remember { mutableStateOf(false) }
    var rest by remember { mutableStateOf<Float?>(null) }
    val saved = remember(device?.descriptor) { device?.descriptor?.let(::savedRemapper) }
    val automatic = remember(device?.descriptor) { device?.autoRemapper() }
    val remapper = saved ?: automatic ?: remember { GamepadRemapper(emptyMap(), emptyMap()) }

    //Se conectó o se desconectó algo
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            val now = connectedPad()
            if (now?.descriptor != device?.descriptor && (now == null || device == null || InputDevice.getDevice(device!!.id) == null)) {
                device = now
                state = PadState()
                rest = null
            }
        }
    }
    LaunchedEffect(measuring) {
        if (!measuring) return@LaunchedEffect
        rest = null
        var worst = 0f
        repeat(30) {
            worst = max(worst, max(hypot(state.left.x, state.left.y), hypot(state.right.x, state.right.y)))
            delay(100)
        }
        rest = worst
        measuring = false
    }

    fun changeDevice(new: InputDevice?) {
        if (new != null && new.descriptor != device?.descriptor) {
            device = new
            state = PadState()
            rest = null
        }
    }

    fun onKey(event: KeyEvent): Boolean {
        if (!event.isGamepadKeyEvent()) return false
        changeDevice(event.device)
        val keyCode = event.padKeyCode()
        val target = remapper.targetOf(keyCode)
        val down = event.action != KeyEvent.ACTION_UP
        PadPart.entries.filter { it.target == target && (it.side == 0f || it.side == hatSide(keyCode)) }
            .filterNot { (it.isTrigger || it.side != 0f) && remapper.hasAxis(event.device, it.target) }
            .forEach { state = state.with(it, down) }
        //Atrás sí cierra, si este control no la usa como botón
        return PadPart.entries.any { it.target == target } || KeyEvent.isGamepadButton(event.keyCode)
    }

    fun onMotion(event: MotionEvent): Boolean {
        if (!event.isGamepadEvent() || event.action != MotionEvent.ACTION_MOVE) return false
        changeDevice(event.device)
        var new = state.copy(
            left = Offset(remapper.valueOf(MotionEvent.AXIS_X, event), remapper.valueOf(MotionEvent.AXIS_Y, event)),
            right = Offset(remapper.valueOf(MotionEvent.AXIS_Z, event), remapper.valueOf(MotionEvent.AXIS_RZ, event))
        )
        PadPart.entries.filter { (it.isTrigger || it.side != 0f) && remapper.hasAxis(event.device, it.target) }.forEach { part ->
            val value = remapper.valueOf(part.target, event) * (if (part.side < 0f) -1f else 1f)
            new = new.with(part, value > 0.5f)
        }
        state = new
        return true
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        PadEvents(onKey = ::onKey, onMotion = ::onMotion)
        Surface(
            modifier = Modifier.padding(16.dp).widthIn(max = 820.dp).fillMaxWidth(),
            shape = MasterCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.pad_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val pad = device
                    if (pad == null) {
                        Text(stringResource(R.string.pad_none), fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.pad_none_help))
                    } else {
                        Text(pad.name, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(
                            listOfNotNull(
                                stringResource(
                                    when (pad.vendorId) {
                                        MICROSOFT -> R.string.pad_kind_xbox
                                        SONY -> R.string.pad_kind_playstation
                                        NINTENDO -> R.string.pad_kind_nintendo
                                        else -> R.string.pad_kind_other
                                    }
                                ),
                                pad.batteryPercent()?.let { stringResource(R.string.pad_battery, it) }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(stringResource(if (saved != null) R.string.pad_by_hand else if (automatic != null) R.string.pad_automatic else R.string.pad_needs_hand))

                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.pad_press_all, state.tried.size, PadPart.entries.size), fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PadPart.entries.forEach { part -> PadChip(part.labelFor(pad.vendorId), part in state.pressed, part in state.tried) }
                                }
                            }
                            Column(Modifier.widthIn(max = 230.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    StickView(stringResource(R.string.pad_stick_left), state.left)
                                    StickView(stringResource(R.string.pad_stick_right), state.right)
                                }
                                TextButton(onClick = { measuring = true }, enabled = !measuring) { Text(stringResource(R.string.pad_measure)) }
                                val worst = rest
                                if (measuring) Text(stringResource(R.string.pad_measuring))
                                else if (worst != null) Text(
                                    stringResource(
                                        when (stickHealth(worst)) {
                                            StickHealth.Good -> R.string.pad_rest_good
                                            StickHealth.Loose -> R.string.pad_rest_loose
                                            StickHealth.Drifting -> R.string.pad_rest_drift
                                        }, (worst * 100).roundToInt()
                                    )
                                )
                                val vibrator = remember(pad.descriptor) { pad.ownVibrator() }
                                if (vibrator != null) TextButton(onClick = {
                                    vibrator.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE))
                                }) { Text(stringResource(R.string.pad_vibrate)) }
                            }
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.generic_close)) }
            }
        }
    }
}

/** Escucha el control en toda la ventana, sin importar qué botón de la pantalla tenga el foco */
@Composable
private fun PadEvents(onKey: (KeyEvent) -> Boolean, onMotion: (MotionEvent) -> Boolean) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val key by rememberUpdatedState(onKey)
    val motion by rememberUpdatedState(onMotion)
    DisposableEffect(window) {
        val before = window.callback
        window.callback = object : Window.Callback by before {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean = key(event) || before.dispatchKeyEvent(event)
            override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean = motion(event) || before.dispatchGenericMotionEvent(event)
        }
        onDispose { window.callback = before }
    }
}

@Composable
private fun PadChip(label: String, pressed: Boolean, tried: Boolean) {
    val neon = masterNeon()
    Box(
        Modifier.clip(MasterCardShape)
            .background(if (pressed) neon else if (tried) neon.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, neon.copy(alpha = if (tried) 1f else 0.25f), MasterCardShape)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(if (tried) "$label ✓" else label, color = if (pressed) Color.Black else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StickView(label: String, value: Offset) {
    val neon = masterNeon()
    val line = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(84.dp)) {
            val radius = size.minDimension / 2f
            drawCircle(line, radius - 2f, style = Stroke(2f))
            drawCircle(line, radius * 0.1f, style = Stroke(1.5f))
            drawCircle(neon, radius * 0.16f, center + value * (radius * 0.84f))
        }
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text("${(value.x * 100).roundToInt()} , ${(value.y * 100).roundToInt()}", style = MaterialTheme.typography.labelSmall)
    }
}

private fun InputDevice.batteryPercent(): Int? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val battery = batteryState
    return if (battery.isPresent && battery.capacity in 0f..1f) (battery.capacity * 100).roundToInt() else null
}

@Suppress("DEPRECATION")
private fun InputDevice.ownVibrator(): Vibrator? =
    (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) vibratorManager.defaultVibrator else vibrator).takeIf { it.hasVibrator() }
