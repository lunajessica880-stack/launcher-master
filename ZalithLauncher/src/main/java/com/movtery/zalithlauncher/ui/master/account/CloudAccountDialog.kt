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

package com.movtery.zalithlauncher.ui.master.account

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.master.MasterButton
import com.movtery.zalithlauncher.ui.master.MasterCardShape
import com.movtery.zalithlauncher.utils.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class CloudStep { Loading, SignIn, SignUp, Confirm, NewTwoStep, TwoStep, Home, Forgot, ForgotCode, Waiting, NewPassword }

/** Mi cuenta: crearla, entrar con doble paso, guardar el avance y recuperarla */
@Composable
fun CloudAccountDialog(onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var step by rememberSaveable { mutableStateOf(CloudStep.Loading) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    var email by rememberSaveable { mutableStateOf("") }
    var user by rememberSaveable { mutableStateOf("") }
    var factorId by rememberSaveable { mutableStateOf("") }
    var factor by remember { mutableStateOf(CloudAccount.pendingFactor) }
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var lostTwoStep by rememberSaveable { mutableStateOf(false) }

    fun go(next: CloudStep) {
        message = null
        password = ""
        again = ""
        code = ""
        step = next
    }

    fun act(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.warning("CloudAccount", "Account request failed", e)
                code = ""
                message = AccountRules.explain(e)
                if (e is CloudError && e.code == "email_not_confirmed") step = CloudStep.Confirm
                if (step == CloudStep.Loading || (CloudAccount.session == null && step in setOf(CloudStep.Home, CloudStep.TwoStep, CloudStep.NewTwoStep, CloudStep.Waiting))) {
                    step = CloudStep.SignIn
                }
            } finally {
                busy = false
            }
        }
    }

    suspend fun continueSession() {
        val session = CloudAccount.session
        when {
            session == null -> go(CloudStep.SignIn)
            session.recovering -> go(CloudStep.Waiting)
            session.twoStep -> go(CloudStep.Home)
            else -> {
                val active = CloudAccount.activeFactor()
                if (active != null) {
                    factorId = active
                    go(CloudStep.TwoStep)
                } else {
                    factor = CloudAccount.pendingFactor ?: CloudAccount.newFactor()
                    go(CloudStep.NewTwoStep)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        CloudAccount.restore()
        if (step in setOf(CloudStep.Loading, CloudStep.NewTwoStep, CloudStep.Home, CloudStep.Waiting)) act { continueSession() }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(
        usePlatformDefaultWidth = false,
        dismissOnClickOutside = false, //Un toque afuera no debe borrar lo que ya se escribió
        decorFitsSystemWindows = false
    )) {
        //Con el teclado abierto casi no queda lugar: se quita el título para que se vea dónde se escribe
        val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        Surface(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(if (typing) 4.dp else 16.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            shape = MasterCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (!typing) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.cloud_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.generic_close)) }
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    message?.let {
                        Text(stringResource(it), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    if (busy || step == CloudStep.Loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    when (step) {
                        CloudStep.Loading -> Unit
                        CloudStep.SignIn -> {
                            Text(stringResource(R.string.cloud_intro))
                            Field(R.string.cloud_email, email, KeyboardType.Email) { email = it.trim() }
                            Field(R.string.cloud_password, password, KeyboardType.Password) { password = it }
                            Action(R.string.cloud_sign_in, !busy && email.isNotEmpty() && password.isNotEmpty()) {
                                act { CloudAccount.signIn(email, password); continueSession() }
                            }
                            Row {
                                TextButton(onClick = { go(CloudStep.SignUp) }) { Text(stringResource(R.string.cloud_create)) }
                                TextButton(onClick = { go(CloudStep.Forgot) }) { Text(stringResource(R.string.cloud_forgot)) }
                            }
                        }
                        CloudStep.SignUp -> {
                            Field(R.string.cloud_username, user, KeyboardType.Ascii) { user = it.trim() }
                            Field(R.string.cloud_email, email, KeyboardType.Email) { email = it.trim() }
                            Field(R.string.cloud_new_password, password, KeyboardType.Password) { password = it }
                            Field(R.string.cloud_again, again, KeyboardType.Password) { again = it }
                            Action(R.string.cloud_create, !busy) {
                                val problem = AccountRules.problem(user, email, password, again)
                                if (problem != null) message = problem
                                else act { CloudAccount.signUp(user, email, password); go(CloudStep.Confirm) }
                            }
                            Back { go(CloudStep.SignIn) }
                        }
                        CloudStep.Confirm -> {
                            Text(stringResource(R.string.cloud_confirm_text, email))
                            val send = { act { CloudAccount.confirm(email, code); continueSession() } }
                            CodeField(R.string.cloud_mail_code, code, send) { code = it }
                            Action(R.string.cloud_continue, !busy && code.length >= 6, send)
                            TextButton(onClick = { go(CloudStep.SignIn); message = R.string.cloud_link_opened_text }) {
                                Text(stringResource(R.string.cloud_link_opened))
                            }
                            TextButton(enabled = !busy, onClick = { act { CloudAccount.resend(email); message = R.string.cloud_resent } }) {
                                Text(stringResource(R.string.cloud_resend))
                            }
                            Back { go(CloudStep.SignIn) }
                        }
                        CloudStep.NewTwoStep -> factor?.let { new ->
                            val send = { act { CloudAccount.verifyFactor(new.id, code); factor = null; go(CloudStep.Home) } }
                            CodeField(R.string.cloud_six_digits, code, send) { code = it }
                            Action(R.string.cloud_continue, !busy && code.length >= 6, send)
                            if (!typing) TwoStepSetup(new)
                        }
                        CloudStep.TwoStep -> {
                            Text(stringResource(R.string.cloud_two_step_text))
                            val send = { act { CloudAccount.verifyFactor(factorId, code); go(CloudStep.Home) } }
                            CodeField(R.string.cloud_six_digits, code, send) { code = it }
                            Action(R.string.cloud_continue, !busy && code.length >= 6, send)
                            SignOut(!busy) { act { CloudAccount.signOut(); go(CloudStep.SignIn) } }
                        }
                        CloudStep.Home -> {
                            var name by remember { mutableStateOf("") }
                            LaunchedEffect(Unit) { name = runCatching { CloudAccount.username() }.getOrDefault("") }
                            Text(
                                text = name.ifEmpty { CloudAccount.session?.email.orEmpty() },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black
                            )
                            Text(stringResource(R.string.cloud_home_text))
                            Action(R.string.cloud_upload, !busy) { act { CloudAccount.upload(); message = R.string.cloud_uploaded } }
                            Action(R.string.cloud_download, !busy) {
                                act { message = if (CloudAccount.download()) R.string.cloud_downloaded else R.string.cloud_nothing_saved }
                            }
                            SignOut(!busy) { act { CloudAccount.signOut(); go(CloudStep.SignIn) } }
                        }
                        CloudStep.Forgot -> {
                            Text(stringResource(R.string.cloud_forgot_text))
                            Field(R.string.cloud_email, email, KeyboardType.Email) { email = it.trim() }
                            Action(R.string.cloud_send_code, !busy && email.isNotEmpty()) {
                                act { CloudAccount.startRecovery(email); go(CloudStep.ForgotCode) }
                            }
                            Back { go(CloudStep.SignIn) }
                        }
                        CloudStep.ForgotCode -> {
                            Text(stringResource(R.string.cloud_forgot_code_text, email))
                            CodeField(R.string.cloud_mail_code, code, {}) { code = it }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .toggleable(lostTwoStep, role = Role.Checkbox) { lostTwoStep = it },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = lostTwoStep, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                                Text(stringResource(R.string.cloud_lost_two_step))
                            }
                            Action(R.string.cloud_ask, !busy && code.length >= 6) {
                                act { CloudAccount.requestRecovery(email, code, lostTwoStep); go(CloudStep.Waiting) }
                            }
                            Back { go(CloudStep.SignIn) }
                        }
                        CloudStep.Waiting -> {
                            var status by remember { mutableStateOf<String?>("pending") }
                            LaunchedEffect(Unit) {
                                while (true) {
                                    try {
                                        status = CloudAccount.recoveryStatus()
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        message = AccountRules.explain(e)
                                    }
                                    when {
                                        CloudAccount.session == null -> { go(CloudStep.SignIn); break }
                                        status == "approved" -> { go(CloudStep.NewPassword); break }
                                        status != "pending" -> break
                                    }
                                    delay(15_000)
                                }
                            }
                            Text(stringResource(if (status == "pending") R.string.cloud_waiting else R.string.cloud_rejected))
                            TextButton(enabled = !busy, onClick = { act { CloudAccount.signOut(); go(CloudStep.SignIn) } }) {
                                Text(stringResource(R.string.cloud_cancel_request))
                            }
                        }
                        CloudStep.NewPassword -> {
                            Text(stringResource(R.string.cloud_approved))
                            Field(R.string.cloud_new_password, password, KeyboardType.Password) { password = it }
                            Field(R.string.cloud_again, again, KeyboardType.Password) { again = it }
                            Action(R.string.cloud_change, !busy) {
                                val problem = AccountRules.problem(null, "a@a.aa", password, again)
                                if (problem != null) message = problem
                                else act {
                                    CloudAccount.finishRecovery(password)
                                    go(CloudStep.SignIn)
                                    message = R.string.cloud_changed
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Field(label: Int, value: String, type: KeyboardType, onChange: (String) -> Unit) = OutlinedTextField(
    modifier = Modifier.fillMaxWidth(),
    value = value,
    onValueChange = onChange,
    label = { Text(stringResource(label)) },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = type, autoCorrectEnabled = false),
    visualTransformation = if (type == KeyboardType.Password) PasswordVisualTransformation() else VisualTransformation.None
)

/** Código de números: se puede escribir, pegar con un toque y mandar desde el teclado */
@Composable
private fun CodeField(label: Int, value: String, onSend: () -> Unit, onChange: (String) -> Unit) {
    val context = LocalContext.current
    fun clean(text: String) = text.filter(Char::isDigit).take(10)
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = value,
        onValueChange = { onChange(clean(it)) },
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, autoCorrectEnabled = false, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (value.length >= 6) onSend() }),
        trailingIcon = {
            TextButton(onClick = {
                val clip = context.getSystemService(ClipboardManager::class.java).primaryClip
                clean(clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()).takeIf { it.isNotEmpty() }?.let(onChange)
            }) { Text(stringResource(R.string.cloud_paste)) }
        }
    )
}

@Composable
private fun Action(text: Int, enabled: Boolean, onClick: () -> Unit) =
    MasterButton(modifier = Modifier.fillMaxWidth(), onClick = { if (enabled) onClick() }) {
        Text(stringResource(text), color = Color.White.copy(alpha = if (enabled) 1f else 0.45f), fontWeight = FontWeight.Bold)
    }

@Composable
private fun Back(onClick: () -> Unit) = TextButton(onClick = onClick) { Text(stringResource(R.string.cloud_back)) }

@Composable
private fun SignOut(enabled: Boolean, onClick: () -> Unit) =
    TextButton(enabled = enabled, onClick = onClick) { Text(stringResource(R.string.cloud_sign_out)) }

@Composable
private fun TwoStepSetup(factor: CloudFactor) {
    val context = LocalContext.current
    var note by remember { mutableStateOf<Int?>(null) }
    Text(stringResource(R.string.cloud_setup_text))
    Action(R.string.cloud_setup_add, true) {
        note = try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(factor.uri)))
            null
        } catch (_: ActivityNotFoundException) {
            R.string.cloud_setup_no_app
        }
    }
    note?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.primary) }
    Text(stringResource(R.string.cloud_setup_manual), style = MaterialTheme.typography.bodySmall)
    Text(factor.secret.chunked(4).joinToString(" "), fontFamily = FontFamily.Monospace)
    TextButton(onClick = {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(
            ClipData.newPlainText("Launcher Master", factor.secret).apply {
                description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
            }
        )
        note = R.string.cloud_setup_copied
    }) { Text(stringResource(R.string.cloud_setup_copy)) }
}
