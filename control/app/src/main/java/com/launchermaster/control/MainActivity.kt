package com.launchermaster.control

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import java.io.IOException
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Night = Color(0xFF030818)
private val Neon = Color(0xFF1F7BFF)
private val Good = Color(0xFF36E06A)
private val Bad = Color(0xFFFF5D7A)
private val Gold = Color(0xFFFFCF3F)
private val Cut = CutCornerShape(10.dp)

class MainActivity : ComponentActivity() {
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val api = (application as ControlApp).api
        val store = (application as ControlApp).store
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Neon, onPrimary = Color.White, background = Night, surface = Color(0xFF0A1533),
                    onBackground = Color.White, onSurface = Color.White, onSurfaceVariant = Color(0xFFB9C7E6), error = Bad
                )
            ) {
                ControlScreen(api, store, onReady = {
                    if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                })
            }
        }
    }
}

private enum class Step { Loading, Welcome, SignIn, SignUp, Confirm, NewCode, Code, Skipped, Requests, Example }

/** Mensajes en palabras sencillas para los errores del servidor */
internal fun explain(error: Throwable): String = when {
    error is ApiError && error.code == "invalid_credentials" -> "El correo o la contraseña no son correctos."
    error is ApiError && error.code == "email_not_confirmed" -> "Primero confirma tu correo."
    error is ApiError && error.code == "otp_expired" -> "Ese código ya venció o no es correcto. Pide otro."
    error is ApiError && error.code in setOf("mfa_verification_failed", "mfa_challenge_expired") -> "Ese código no es correcto. Escribe el que sale ahora."
    error is ApiError && error.code == "weak_password" -> "Esa contraseña es muy fácil. Usa una más larga."
    error is ApiError && error.code in setOf("user_already_exists", "email_exists") -> "Ese correo ya tiene cuenta. Toca Entrar."
    error is ApiError && error.code == "email_address_not_authorized" -> "Falta terminar de conectar el correo de la app."
    error is ApiError && error.code.startsWith("over_") -> "Fueron muchos intentos. Espera un poco."
    error is ApiError && error.status == 500 -> "No se pudo crear. Quizá ese nombre de usuario ya existe."
    error is ApiError && error.code == "P0002" -> "Esa solicitud ya se había decidido."
    error is ApiError -> "El servidor respondió con un error (${error.status})."
    error is IOException -> "No hay conexión. Revisa tu internet."
    else -> "Algo salió mal. Prueba otra vez."
}

internal fun signUpProblem(username: String, email: String, password: String): String? = when {
    !Regex("[A-Za-z0-9_]{3,16}").matches(username) -> "El usuario lleva de 3 a 16 letras, números o guion bajo."
    !Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+").matches(email) -> "Revisa el correo."
    password.length < 10 -> "La contraseña necesita al menos 10 caracteres."
    else -> null
}

@Composable
private fun ControlScreen(api: Api, store: SessionStore, onReady: () -> Unit) {
    val scope = rememberCoroutineScope()
    var step by rememberSaveable { mutableStateOf(Step.Loading) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var email by rememberSaveable { mutableStateOf("") }
    var factorId by rememberSaveable { mutableStateOf("") }
    var factor by remember { mutableStateOf<NewFactor?>(null) }

    fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = explain(e)
                if (api.session == null && step in setOf(Step.NewCode, Step.Code, Step.Skipped, Step.Requests, Step.Loading)) step = Step.Welcome
            } finally {
                busy = false
            }
        }
    }

    suspend fun afterSignIn() {
        if (api.session?.twoStep == true) {
            step = Step.Requests
            return
        }
        val verified = api.verifiedFactor()
        if (verified != null) {
            factorId = verified
            step = Step.Code
        } else if (store.twoStepSkipped) {
            step = Step.Skipped
        } else {
            factor = api.newFactor().also { factorId = it.id }
            step = Step.NewCode
        }
    }

    LaunchedEffect(Unit) {
        when {
            api.session == null -> if (step !in setOf(Step.Confirm, Step.SignIn, Step.SignUp, Step.Example)) step = Step.Welcome
            step == Step.Loading || step == Step.NewCode -> run { afterSignIn() }
        }
    }

    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Night, Color(0xFF0B2A6B), Night))),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.safeDrawingPadding().imePadding().widthIn(max = 560.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Header()
            message?.let { Panel(Bad) { Text(it, color = Color.White, fontWeight = FontWeight.Bold) } }
            when (step) {
                Step.Loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                Step.Welcome -> Panel {
                    Title("Tu app de seguridad")
                    Body("Aquí apruebas o rechazas cuando alguien quiere recuperar su cuenta de Launcher Master.")
                    Main("Entrar") { message = null; step = Step.SignIn }
                    Second("Crear mi cuenta") { message = null; step = Step.SignUp }
                    Second("Ver un ejemplo") { message = null; step = Step.Example }
                }
                Step.SignIn -> SignInForm(email, busy, onBack = { step = Step.Welcome }) { mail, password ->
                    email = mail
                    run {
                        try {
                            api.signIn(mail, password)
                        } catch (e: ApiError) {
                            if (e.code == "email_not_confirmed") step = Step.Confirm
                            throw e
                        }
                        afterSignIn()
                    }
                }
                Step.SignUp -> SignUpForm(busy, onProblem = { message = it }, onBack = { step = Step.Welcome }) { user, mail, password ->
                    email = mail
                    run { api.signUp(user, mail, password); step = Step.Confirm }
                }
                Step.Confirm -> ConfirmForm(
                    email, busy,
                    onCode = { code -> run { api.confirmEmail(email, code); afterSignIn() } },
                    onResend = { run { api.resend(email); message = "Te mandé otro correo." } },
                    onSignIn = { message = null; step = Step.SignIn }
                )
                Step.NewCode -> factor?.let { new ->
                    NewTwoStep(new, busy) { code -> run { api.verifyFactor(new.id, code); factor = null; step = Step.Requests } }
                    Second("Omitir por ahora") {
                        message = null
                        store.twoStepSkipped = true
                        factor = null
                        step = Step.Skipped
                    }
                }
                Step.Skipped -> Panel(Gold) {
                    Title("Ya entraste")
                    Body("Omitiste el doble paso. Para ver y aprobar solicitudes de verdad sí hace falta, porque así nadie puede aprobar por ti aunque sepa tu contraseña.")
                    Main("Activar el doble paso", !busy) { store.twoStepSkipped = false; run { afterSignIn() } }
                    Second("Ver un ejemplo") { message = null; step = Step.Example }
                    Second("Salir") { run { api.signOut(); step = Step.Welcome } }
                }
                Step.Code -> Panel {
                    Title("Doble paso")
                    Body("Abre tu app de códigos y escribe el de Launcher Master.")
                    CodeEntry("Código de 6 números", busy) { code -> run { api.verifyFactor(factorId, code); step = Step.Requests } }
                    Second("Salir") { run { api.signOut(); step = Step.Welcome } }
                }
                Step.Requests -> {
                    LaunchedEffect(Unit) { onReady() }
                    Requests(
                        load = { api.recoveries() },
                        decide = { id, approve -> api.decide(id, approve) },
                        email = api.session?.email.orEmpty(),
                        onSignOut = { run { api.signOut(); step = Step.Welcome } }
                    )
                }
                Step.Example -> {
                    val samples = remember { mutableStateOf(exampleRecoveries()) }
                    Panel(Gold) { Body("Esto es un ejemplo. Son cuentas inventadas y no cambia nada de verdad.") }
                    Requests(
                        load = { samples.value },
                        decide = { id, approve ->
                            samples.value = samples.value.map { if (it.id == id) it.copy(status = if (approve) "approved" else "rejected") else it }
                        },
                        email = "ejemplo",
                        onSignOut = { step = if (api.session != null) Step.Skipped else Step.Welcome }
                    )
                }
            }
            if (busy && step != Step.Loading) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

private fun exampleRecoveries(): List<Recovery> {
    val now = OffsetDateTime.now()
    return listOf(
        Recovery(3, "Ejemplo_Ana", "Celular que ya usaba", true, false, "pending", now.minusMinutes(4).toString()),
        Recovery(2, "Ejemplo_Beto", "Celular desconocido", false, true, "pending", now.minusHours(2).toString()),
        Recovery(1, "Ejemplo_Caro", "Tableta", true, false, "approved", now.minusDays(1).toString())
    )
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Canvas(Modifier.size(46.dp, 36.dp)) {
            val w = size.width
            val h = size.height
            val crown = Path().apply {
                moveTo(w * .14f, h * .9f); lineTo(w * .04f, h * .3f); lineTo(w * .29f, h * .52f); lineTo(w * .5f, h * .08f)
                lineTo(w * .71f, h * .52f); lineTo(w * .96f, h * .3f); lineTo(w * .86f, h * .9f); close()
            }
            drawPath(crown, Gold)
        }
        Column {
            Text("Launcher Master", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, color = Color.White)
            Text("Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF8FBCFF))
        }
    }
}

@Composable
private fun Panel(color: Color = Neon, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().background(Color(0xE60A1533), Cut).border(1.5.dp, color, Cut).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun Title(text: String) = Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)

@Composable
private fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Main(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, color: Color = Color(0xFF1558C0), onClick: () -> Unit) = Button(
    onClick = onClick, enabled = enabled, shape = Cut, modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
    colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White)
) { Text(text, fontWeight = FontWeight.Bold) }

@Composable
private fun Second(text: String, onClick: () -> Unit) = OutlinedButton(
    onClick = onClick, shape = Cut, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
) { Text(text, color = Color.White) }

@Composable
private fun Field(label: String, value: String, type: KeyboardType, onChange: (String) -> Unit) = OutlinedTextField(
    value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true, shape = Cut,
    modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = type, autoCorrectEnabled = false),
    visualTransformation = if (type == KeyboardType.Password) PasswordVisualTransformation() else VisualTransformation.None
)

@Composable
private fun CodeEntry(label: String, busy: Boolean, onCode: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    Field(label, code, KeyboardType.Number) { text -> code = text.filter(Char::isDigit).take(10) }
    Main("Continuar", enabled = !busy && code.length >= 6) { onCode(code) }
}

@Composable
private fun SignInForm(start: String, busy: Boolean, onBack: () -> Unit, onSubmit: (String, String) -> Unit) = Panel {
    var email by rememberSaveable { mutableStateOf(start) }
    var password by remember { mutableStateOf("") }
    Title("Entrar")
    Field("Correo", email, KeyboardType.Email) { email = it.trim() }
    Field("Contraseña", password, KeyboardType.Password) { password = it }
    Main("Entrar", enabled = !busy && email.isNotEmpty() && password.isNotEmpty()) { onSubmit(email, password) }
    Second("Regresar", onBack)
}

@Composable
private fun SignUpForm(
    busy: Boolean, onProblem: (String) -> Unit, onBack: () -> Unit, onSubmit: (String, String, String) -> Unit
) = Panel {
    var user by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    Title("Crear mi cuenta")
    Body("Usa tu correo de siempre, no el Gmail de la app.")
    Field("Usuario", user, KeyboardType.Ascii) { user = it.trim() }
    Field("Correo", email, KeyboardType.Email) { email = it.trim() }
    Field("Contraseña nueva", password, KeyboardType.Password) { password = it }
    Field("Escríbela otra vez", again, KeyboardType.Password) { again = it }
    Main("Crear cuenta", enabled = !busy) {
        val problem = signUpProblem(user, email, password) ?: if (password != again) "Las contraseñas no son iguales." else null
        if (problem != null) onProblem(problem) else onSubmit(user, email, password)
    }
    Second("Regresar", onBack)
}

@Composable
private fun ConfirmForm(email: String, busy: Boolean, onCode: (String) -> Unit, onResend: () -> Unit, onSignIn: () -> Unit) = Panel {
    Title("Confirma tu correo")
    Body("Te mandé un correo a $email. Si trae un código, escríbelo aquí. Si trae un enlace, ábrelo y luego toca Ya lo confirmé.")
    CodeEntry("Código del correo", busy, onCode)
    Second("Ya lo confirmé con el enlace", onSignIn)
    TextButton(onClick = onResend, enabled = !busy) { Text("Mandar otra vez", color = Color.White) }
}

@Composable
private fun NewTwoStep(factor: NewFactor, busy: Boolean, onCode: (String) -> Unit) = Panel {
    val context = LocalContext.current
    var note by remember { mutableStateOf<String?>(null) }
    Title("Activa el doble paso")
    Body("1. Instala una app de códigos, como Google Authenticator.\n2. Toca Agregar a mi app de códigos.\n3. Escribe aquí los 6 números que te dé.")
    Main("Agregar a mi app de códigos") {
        note = try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(factor.uri)))
            null
        } catch (_: ActivityNotFoundException) {
            "No encontré una app de códigos. Instala una, o copia la clave y agrégala a mano."
        }
    }
    note?.let { Text(it, color = Gold) }
    Body("Si prefieres agregarla a mano, esta es la clave. No se la pases a nadie.")
    SelectionContainer { Text(factor.secret.chunked(4).joinToString(" "), fontFamily = FontFamily.Monospace, color = Color.White) }
    TextButton(onClick = {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(
            ClipData.newPlainText("Clave", factor.secret).apply {
                description.extras = android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
            }
        )
        note = "Clave copiada."
    }) { Text("Copiar la clave", color = Color.White) }
    CodeEntry("Código de 6 números", busy, onCode)
}

@Composable
private fun ColumnScope.Requests(
    load: suspend () -> List<Recovery>,
    decide: suspend (Long, Boolean) -> Unit,
    email: String,
    onSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<Recovery>?>(null) }
    var notOwner by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf<Pair<Recovery, Boolean>?>(null) }

    suspend fun refresh() {
        try {
            list = load()
            notOwner = false
            problem = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiError) {
            if (e.code == "42501") notOwner = true else problem = explain(e)
        } catch (e: IOException) {
            problem = explain(e)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            refresh()
            delay(20_000)
        }
    }

    asking?.let { (request, approve) ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(if (approve) "¿Aprobar a ${request.username}?" else "¿Rechazar a ${request.username}?") },
            text = {
                Text(
                    when {
                        !approve -> "No podrá cambiar su contraseña con esta solicitud."
                        request.knownDevice -> "Podrá poner una contraseña nueva. Aprueba solo si sabes que es esa persona."
                        else -> "Cuidado: es un celular que esa cuenta nunca ha usado. Pregúntale por otro medio antes de aprobar."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    asking = null
                    working = true
                    scope.launch {
                        try {
                            decide(request.id, approve)
                            refresh()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            refresh()
                            problem = explain(e)
                        } finally {
                            working = false
                        }
                    }
                }) { Text(if (approve) "Sí, aprobar" else "Sí, rechazar", color = if (approve) Good else Bad) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text("Cancelar") } }
        )
    }

    problem?.let { Panel(Bad) { Text(it, color = Color.White) } }
    val shown = list
    when {
        notOwner -> Panel(Gold) {
            Title("Falta un paso")
            Body("Tu cuenta $email ya está lista, pero todavía no está marcada como dueña. Dile a Claude que ya la creaste.")
        }
        shown == null -> if (problem == null) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
        else -> {
            val pending = shown.filter { it.status == "pending" }
            Title(if (pending.isEmpty()) "No hay solicitudes" else "Por decidir (${pending.size})")
            if (pending.isEmpty()) Body("Cuando alguien quiera recuperar su cuenta, sale aquí y te llega un aviso.")
            pending.forEach { request ->
                Panel(if (request.knownDevice) Neon else Bad) {
                    Title(request.username)
                    Text(
                        if (request.knownDevice) "Celular conocido: ${request.device}" else "Celular desconocido: ${request.device}",
                        color = if (request.knownDevice) Good else Bad, fontWeight = FontWeight.Bold
                    )
                    Body("Confirmó su correo · ${whenText(request.createdAt)}")
                    if (request.lostTwoStep) Text("También dice que perdió su doble paso.", color = Gold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Main("Rechazar", !working, Modifier.weight(1f), Color(0xFFA32140)) { asking = request to false }
                        Main("Aprobar", !working, Modifier.weight(1f), Color(0xFF137A3A)) { asking = request to true }
                    }
                }
            }
            val done = shown.filter { it.status != "pending" }
            if (done.isNotEmpty()) Title("Anteriores")
            done.take(20).forEach { request ->
                Panel(Color(0xFF33466F)) {
                    Text(request.username, color = Color.White, fontWeight = FontWeight.Bold)
                    Body("${statusText(request.status)} · ${whenText(request.createdAt)}")
                }
            }
        }
    }
    Second("Salir", onSignOut)
}

internal fun statusText(status: String): String = when (status) {
    "approved" -> "Aprobada"
    "rejected" -> "Rechazada"
    "used" -> "Aprobada, ya cambió su contraseña"
    else -> "Pendiente"
}

internal fun whenText(date: String, zone: ZoneId = ZoneId.systemDefault()): String = runCatching {
    OffsetDateTime.parse(date).atZoneSameInstant(zone)
        .format(DateTimeFormatter.ofPattern("d 'de' MMMM, h:mm a", Locale.forLanguageTag("es-MX")))
}.getOrDefault(date)
