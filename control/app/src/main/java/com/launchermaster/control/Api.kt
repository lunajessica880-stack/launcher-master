package com.launchermaster.control

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class ApiError(val status: Int, val code: String, message: String) : IOException(message)

data class Recovery(
    val id: Long,
    val username: String,
    val device: String,
    val knownDevice: Boolean,
    val lostTwoStep: Boolean,
    val status: String,
    val createdAt: String
)

data class NewFactor(val id: String, val secret: String, val uri: String)

internal fun parseRecoveries(text: String): List<Recovery> {
    val array = JSONArray(text)
    return List(array.length()) { i ->
        val o = array.getJSONObject(i)
        Recovery(
            o.getLong("id"), o.getString("username"), o.getString("device_name"), o.getBoolean("known_device"),
            o.getBoolean("lost_two_step"), o.getString("status"), o.getString("created_at")
        )
    }
}

/** Habla con el servidor de cuentas. Cada permiso se decide allá, no aquí */
class Api(private val store: SessionStore) {
    var session: Session? = store.load()
        private set
    private val refreshLock = Mutex()

    private suspend fun call(method: String, path: String, body: JSONObject? = null, token: String? = null): String =
        withContext(Dispatchers.IO) {
            val connection = URL(BuildConfig.SUPABASE_URL + path).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = method
                connection.connectTimeout = 15000
                connection.readTimeout = 20000
                connection.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
                token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.outputStream.use { it.write(body.toString().toByteArray()) }
                }
                val status = connection.responseCode
                val text = (if (status < 400) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (status >= 400) {
                    val json = runCatching { JSONObject(text) }.getOrNull()
                    throw ApiError(
                        status,
                        json?.optString("error_code")?.ifEmpty { null } ?: json?.optString("code").orEmpty(),
                        json?.optString("msg")?.ifEmpty { null } ?: json?.optString("message")?.ifEmpty { null } ?: "HTTP $status"
                    )
                }
                text
            } finally {
                connection.disconnect()
            }
        }

    private fun keep(text: String): Session {
        val json = JSONObject(text)
        return Session(
            json.getString("access_token"),
            json.getString("refresh_token"),
            System.currentTimeMillis() + json.getLong("expires_in") * 1000,
            json.getJSONObject("user").optString("email")
        ).also { session = it; store.save(it) }
    }

    /** Token vigente; lo renueva una sola vez aunque lo pidan la pantalla y el aviso a la vez */
    private suspend fun token(): String = refreshLock.withLock {
        val current = session ?: throw ApiError(401, "no_session", "Sin sesión")
        if (current.expiresAt - System.currentTimeMillis() > 60_000) return@withLock current.access
        try {
            keep(call("POST", "/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", current.refresh))).access
        } catch (e: ApiError) {
            if (e.status in 400..403) signOutLocally()
            throw e
        }
    }

    suspend fun signUp(username: String, email: String, password: String) {
        call(
            "POST", "/auth/v1/signup",
            JSONObject().put("email", email).put("password", password).put("data", JSONObject().put("username", username))
        )
    }

    suspend fun confirmEmail(email: String, code: String) {
        keep(call("POST", "/auth/v1/verify", JSONObject().put("type", "signup").put("email", email).put("token", code)))
    }

    suspend fun resend(email: String) {
        call("POST", "/auth/v1/resend", JSONObject().put("type", "signup").put("email", email))
    }

    suspend fun signIn(email: String, password: String) {
        keep(call("POST", "/auth/v1/token?grant_type=password", JSONObject().put("email", email).put("password", password)))
    }

    /** Doble paso ya activado, o null si falta activarlo */
    suspend fun verifiedFactor(): String? {
        val factors = JSONObject(call("GET", "/auth/v1/user", token = token())).optJSONArray("factors") ?: return null
        for (i in 0 until factors.length()) {
            val factor = factors.getJSONObject(i)
            if (factor.optString("status") == "verified" && factor.optString("factor_type") == "totp") return factor.getString("id")
        }
        // Intentos que quedaron a medias: estorban para crear uno nuevo
        for (i in 0 until factors.length()) {
            val id = factors.getJSONObject(i).getString("id")
            runCatching { call("DELETE", "/auth/v1/factors/$id", token = token()) }
        }
        return null
    }

    suspend fun newFactor(): NewFactor {
        val json = JSONObject(
            call(
                "POST", "/auth/v1/factors",
                JSONObject().put("factor_type", "totp").put("friendly_name", "Control").put("issuer", "Launcher Master"),
                token()
            )
        )
        val totp = json.getJSONObject("totp")
        return NewFactor(json.getString("id"), totp.getString("secret"), totp.getString("uri"))
    }

    suspend fun verifyFactor(id: String, code: String) {
        val path = "/auth/v1/factors/" + URLEncoder.encode(id, "UTF-8")
        val challenge = JSONObject(call("POST", "$path/challenge", JSONObject(), token())).getString("id")
        keep(call("POST", "$path/verify", JSONObject().put("challenge_id", challenge).put("code", code), token()))
    }

    suspend fun recoveries(): List<Recovery> =
        parseRecoveries(call("POST", "/rest/v1/rpc/list_recoveries", JSONObject(), token()))

    suspend fun decide(id: Long, approve: Boolean) {
        call("POST", "/rest/v1/rpc/decide_recovery", JSONObject().put("p_id", id).put("p_approve", approve), token())
    }

    suspend fun signOut() {
        runCatching { call("POST", "/auth/v1/logout?scope=local", JSONObject(), token()) }
        signOutLocally()
    }

    private fun signOutLocally() {
        session = null
        store.save(null)
    }
}
