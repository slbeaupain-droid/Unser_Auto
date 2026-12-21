package de.unserauto.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the connection settings. The Home Assistant token is encrypted with an AES-GCM key
 * that lives in the Android Keystore and never leaves it. Backups are disabled in the manifest.
 * Never log the token.
 */
class SecureStore(context: Context) {

    private val prefs = context.getSharedPreferences("connection", Context.MODE_PRIVATE)

    data class Connection(val baseUrl: String, val token: String)

    var vehicleName: String?
        get() = prefs.getString(KEY_NAME, null)
        set(value) = prefs.edit().putString(KEY_NAME, value?.trim()?.take(30)).apply()

    /** Name of the chosen accent color (not secret). */
    var accent: String?
        get() = prefs.getString(KEY_ACCENT, null)
        set(value) = prefs.edit().putString(KEY_ACCENT, value).apply()

    /** When the car was last woken up from this phone, epoch millis; used for the 5-minute lock. */
    var lastWakeMillis: Long
        get() = prefs.getLong(KEY_WAKE, 0L)
        set(value) = prefs.edit().putLong(KEY_WAKE, value).apply()

    fun load(): Connection? {
        val url = prefs.getString(KEY_URL, null) ?: return null
        val blob = prefs.getString(KEY_TOKEN, null) ?: return null
        val token = runCatching { decrypt(blob) }.getOrNull() ?: return null
        return Connection(url, token)
    }

    fun save(connection: Connection) {
        prefs.edit()
            .putString(KEY_URL, connection.baseUrl)
            .putString(KEY_TOKEN, encrypt(connection.token))
            .apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_URL).remove(KEY_TOKEN).apply()
        runCatching { keyStore().deleteEntry(KEY_ALIAS) }
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun key(): SecretKey {
        (keyStore().getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val data = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        return Base64.encodeToString(byteArrayOf(iv.size.toByte()) + iv + data, Base64.NO_WRAP)
    }

    private fun decrypt(blob: String): String {
        val bytes = Base64.decode(blob, Base64.NO_WRAP)
        val ivLength = bytes[0].toInt()
        require(ivLength in 12..16 && bytes.size > 1 + ivLength)
        val iv = bytes.copyOfRange(1, 1 + ivLength)
        val data = bytes.copyOfRange(1 + ivLength, bytes.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(data), Charsets.UTF_8)
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "ha_token_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_URL = "base_url"
        const val KEY_TOKEN = "token"
        const val KEY_NAME = "vehicle_name"
        const val KEY_ACCENT = "accent"
        const val KEY_WAKE = "last_wake"
    }
}
