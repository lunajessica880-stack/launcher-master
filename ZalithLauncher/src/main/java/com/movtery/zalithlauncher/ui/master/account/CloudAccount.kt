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

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.ui.master.ThemeCatalog
import com.movtery.zalithlauncher.ui.master.pass.PassStore
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import java.time.Instant
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class CloudError(val status: Int, val code: String) : IOException("HTTP $status $code")

/** @param recovering entró con el código del correo para recuperar su cuenta, sin contraseña */
data class CloudSession(
    val access: String,
    val refresh: String,
    val expiresAt: Long,
    val email: String,
    val recovering: Boolean
) {
    private fun claim(name: String): String = runCatching {
        JSONObject(String(java.util.Base64.getUrlDecoder().decode(access.split('.')[1]))).optString(name)
    }.getOrDefault("")

    val twoStep: Boolean get() = claim("aal") == "aal2"
    val userId: String get() = claim("sub")
}

data class CloudFactor(val id: String, val secret: String, val uri: String)

/** Cuentas de Launcher Master. Los permisos los decide el servidor; aquí solo se le pregunta */
object CloudAccount {
    private const val URL_BASE = "https://lnsxtxtapxcnvablkbhs.supabase.co"
    /** Clave pública: no da permisos por sí sola */
    private const val PUBLIC_KEY = "sb_publishable_bwsSXbWtRa6WukJJa4qHaA_anVcoSuW"
    private const val SAVED = "cloud_session"
    private const val DEVICE = "cloud_device"

    var session: CloudSession? = null
        private set
    private var loaded = false

    /**
     * La clave que se está agregando a la app de códigos. Se guarda mientras la app siga viva: si al ir por el código
     * se pidiera otra clave, el código que trae la persona ya no serviría.
     */
    var pendingFactor: CloudFactor? = null
        private set
    private val refreshLock = Mutex()

    suspend fun restore(): CloudSession? = withContext(Dispatchers.IO) {
        if (!loaded) {
            session = load()
            loaded = true
        }
        session
    }

    private suspend fun call(
        method: String,
        path: String,
        body: Any? = null,
        token: String? = null,
        prefer: String? = null
    ): String = withContext(Dispatchers.IO) {
        val connection = URL(URL_BASE + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15000
            connection.readTimeout = 20000
            connection.setRequestProperty("apikey", PUBLIC_KEY)
            token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            prefer?.let { connection.setRequestProperty("Prefer", it) }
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
                throw CloudError(status, json?.optString("error_code")?.ifEmpty { null } ?: json?.optString("code").orEmpty())
            }
            text
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun keep(text: String, recovering: Boolean = false) {
        val json = JSONObject(text)
        val new = CloudSession(
            json.getString("access_token"),
            json.getString("refresh_token"),
            System.currentTimeMillis() + json.getLong("expires_in") * 1000,
            json.getJSONObject("user").optString("email"),
            recovering
        )
        session = new
        withContext(Dispatchers.IO) { save(new) }
    }

    private suspend fun token(): String = refreshLock.withLock {
        val current = session ?: throw CloudError(401, "no_session")
        if (current.expiresAt - System.currentTimeMillis() > 60_000) return@withLock current.access
        try {
            keep(call("POST", "/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", current.refresh)), current.recovering)
        } catch (e: CloudError) {
            if (e.status in 400..403) forget()
            throw e
        }
        session!!.access
    }

    // --- Crear cuenta y entrar ---

    suspend fun signUp(username: String, email: String, password: String) {
        val data = JSONObject().put("username", username)
        call("POST", "/auth/v1/signup", JSONObject().put("email", email).put("password", password).put("data", data))
    }

    suspend fun resend(email: String) {
        call("POST", "/auth/v1/resend", JSONObject().put("type", "signup").put("email", email))
    }

    suspend fun confirm(email: String, code: String) = keep(verify("signup", email, code))

    suspend fun signIn(email: String, password: String) =
        keep(call("POST", "/auth/v1/token?grant_type=password", JSONObject().put("email", email).put("password", password)))

    private suspend fun verify(type: String, email: String, code: String) =
        call("POST", "/auth/v1/verify", JSONObject().put("type", type).put("email", email).put("token", code))

    // --- Doble paso ---

    suspend fun activeFactor(): String? {
        val factors = JSONObject(call("GET", "/auth/v1/user", token = token())).optJSONArray("factors") ?: return null
        val list = List(factors.length()) { factors.getJSONObject(it) }
        list.find { it.optString("status") == "verified" && it.optString("factor_type") == "totp" }?.let { return it.getString("id") }
        //Intentos a medias: estorban para crear uno nuevo
        list.forEach { factor -> runCatching { call("DELETE", "/auth/v1/factors/${factor.getString("id")}", token = token()) } }
        return null
    }

    suspend fun newFactor(): CloudFactor {
        val request = JSONObject().put("factor_type", "totp").put("friendly_name", "Launcher").put("issuer", "Launcher Master")
        val json = JSONObject(call("POST", "/auth/v1/factors", request, token()))
        val totp = json.getJSONObject("totp")
        return CloudFactor(json.getString("id"), totp.getString("secret"), totp.getString("uri")).also { pendingFactor = it }
    }

    suspend fun verifyFactor(id: String, code: String) {
        val path = "/auth/v1/factors/" + URLEncoder.encode(id, "UTF-8")
        val challenge = JSONObject(call("POST", "$path/challenge", JSONObject(), token())).getString("id")
        keep(call("POST", "$path/verify", JSONObject().put("challenge_id", challenge).put("code", code), token()))
        pendingFactor = null
        //Así, al recuperar la cuenta, se sabe si el celular ya era de esta persona
        runCatching {
            val device = JSONObject().put("user_id", session!!.userId).put("device_id", deviceId())
                .put("name", deviceName()).put("last_seen", Instant.now().toString())
            call(
                "POST", "/rest/v1/known_devices?on_conflict=user_id,device_id", JSONArray().put(device),
                token(), "resolution=merge-duplicates,return=minimal"
            )
        }
    }

    // --- Guardar y traer el avance ---

    suspend fun username(): String =
        JSONArray(call("GET", "/rest/v1/profiles?select=username", token = token())).optJSONObject(0)?.optString("username").orEmpty()

    suspend fun upload() {
        val data = JSONObject().put("pass", PassStore.export()).put("themes", ThemeCatalog.export())
        val row = JSONObject().put("user_id", session?.userId).put("data", data).put("updated_at", Instant.now().toString())
        call(
            "POST", "/rest/v1/user_saves?on_conflict=user_id", JSONArray().put(row),
            token(), "resolution=merge-duplicates,return=minimal"
        )
    }

    /** @return false si todavía no hay nada guardado en la cuenta */
    suspend fun download(): Boolean {
        val row = JSONArray(call("GET", "/rest/v1/user_saves?select=data", token = token())).optJSONObject(0) ?: return false
        val data = row.getJSONObject("data")
        data.optJSONObject("pass")?.let { withContext(Dispatchers.IO) { PassStore.import(it) } }
        data.optJSONObject("themes")?.let(ThemeCatalog::import)
        PassStore.refresh()
        return true
    }

    // --- Olvidé mi contraseña ---

    suspend fun startRecovery(email: String) {
        call("POST", "/auth/v1/recover", JSONObject().put("email", email))
    }

    suspend fun requestRecovery(email: String, code: String, lostTwoStep: Boolean) {
        keep(verify("recovery", email, code), recovering = true)
        call(
            "POST", "/rest/v1/rpc/request_recovery",
            JSONObject().put("p_device_id", deviceId()).put("p_device_name", deviceName()).put("p_lost_two_step", lostTwoStep), token()
        )
    }

    /** pending, approved, rejected o used; null si no hay solicitud */
    suspend fun recoveryStatus(): String? =
        JSONArray(call("GET", "/rest/v1/recovery_requests?select=status&order=id.desc&limit=1", token = token()))
            .optJSONObject(0)?.optString("status")

    suspend fun finishRecovery(password: String) {
        call("POST", "/functions/v1/finish-recovery", JSONObject().put("password", password), token())
        forget()
    }

    suspend fun signOut() {
        runCatching { call("POST", "/auth/v1/logout?scope=local", JSONObject(), token()) }
        forget()
    }

    private fun forget() {
        session = null
        pendingFactor = null
        launcherMMKV().removeValueForKey(SAVED)
    }

    // --- Este celular ---

    private fun deviceId(): String {
        val store = launcherMMKV()
        store.getString(DEVICE, "").orEmpty().ifEmpty { null }?.let { return it }
        return UUID.randomUUID().toString().also { store.putString(DEVICE, it) }
    }

    private fun deviceName(): String = "${Build.MANUFACTURER} ${Build.MODEL}".take(60)

    // --- Sesión cifrada con una llave que no sale del teléfono ---

    private const val KEY_ALIAS = "launcher_master_cloud"
    private const val CIPHER = "AES/GCM/NoPadding"

    private fun key(): SecretKey {
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keys.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            )
        }.generateKey()
    }

    private fun save(session: CloudSession) {
        val json = JSONObject().put("a", session.access).put("r", session.refresh).put("e", session.expiresAt)
            .put("m", session.email).put("v", session.recovering)
        val cipher = Cipher.getInstance(CIPHER).apply { init(Cipher.ENCRYPT_MODE, key()) }
        launcherMMKV().putString(SAVED, Base64.encodeToString(cipher.iv + cipher.doFinal(json.toString().toByteArray()), Base64.NO_WRAP))
    }

    private fun load(): CloudSession? = runCatching {
        val bytes = Base64.decode(launcherMMKV().getString(SAVED, "").orEmpty().ifEmpty { return null }, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(CIPHER).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, 12)) }
        val json = JSONObject(String(cipher.doFinal(bytes, 12, bytes.size - 12)))
        CloudSession(json.getString("a"), json.getString("r"), json.getLong("e"), json.getString("m"), json.getBoolean("v"))
    }.getOrNull()
}
