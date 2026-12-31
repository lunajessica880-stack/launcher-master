package com.launchermaster.control

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

data class Session(val access: String, val refresh: String, val expiresAt: Long, val email: String) {
    val twoStep: Boolean get() = tokenClaim(access, "aal") == "aal2"
}

/** Lee un dato del token. Solo sirve para decidir qué pantalla mostrar: quien manda es el servidor */
internal fun tokenClaim(token: String, name: String): String? = runCatching {
    val body = String(java.util.Base64.getUrlDecoder().decode(token.split('.')[1]))
    JSONObject(body).optString(name).ifEmpty { null }
}.getOrNull()

/** Guarda la sesión cifrada con una llave que no sale del teléfono */
class SessionStore(context: Context) {
    private val store = context.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    fun load(): Session? = runCatching {
        val saved = store.getString("datos", null) ?: return null
        val bytes = Base64.decode(saved, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(MODE).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, 12)) }
        val json = JSONObject(String(cipher.doFinal(bytes, 12, bytes.size - 12)))
        Session(json.getString("a"), json.getString("r"), json.getLong("e"), json.getString("m"))
    }.getOrNull()

    fun save(session: Session?) {
        if (session == null) {
            store.edit().clear().apply()
            return
        }
        val json = JSONObject().put("a", session.access).put("r", session.refresh).put("e", session.expiresAt).put("m", session.email)
        val cipher = Cipher.getInstance(MODE).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val bytes = cipher.iv + cipher.doFinal(json.toString().toByteArray())
        store.edit().putString("datos", Base64.encodeToString(bytes, Base64.NO_WRAP)).apply()
    }

    var lastNotified: Long
        get() = store.getLong("ultimo_aviso", 0)
        set(value) = store.edit().putLong("ultimo_aviso", value).apply()

    /** Dejó el doble paso para después. Sin él, el servidor no muestra ni acepta nada */
    var twoStepSkipped: Boolean
        get() = store.getBoolean("doble_paso_despues", false)
        set(value) = store.edit().putBoolean("doble_paso_despues", value).apply()

    private fun key(): SecretKey {
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keys.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            )
        }.generateKey()
    }

    private companion object {
        const val ALIAS = "launcher_master_control"
        const val MODE = "AES/GCM/NoPadding"
    }
}
