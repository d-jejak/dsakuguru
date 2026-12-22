package com.example.util

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.example.model.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SavedLoginAccount(
    val email: String,
    val fullName: String,
    val role: UserRole,
    val lastUsedAt: Long
)

/**
 * Encrypts remembered login credentials locally on device using a device-bound
 * Android Keystore AES-256-GCM key (never stores plaintext passwords).
 */
class SavedLoginVault(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _savedAccounts = MutableStateFlow<List<SavedLoginAccount>>(emptyList())
    val savedAccounts: StateFlow<List<SavedLoginAccount>> = _savedAccounts.asStateFlow()

    init {
        _savedAccounts.value = loadAccountSummaries()
    }

    fun saveAccount(
        email: String,
        password: String,
        fullName: String,
        role: UserRole
    ) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.isBlank()) return
        try {
            val encrypted = encrypt(password) ?: return
            val existing = readRawArray()
            val updated = JSONArray()

            // Place the most recently used account first
            updated.put(
                JSONObject().apply {
                    put("email", cleanEmail)
                    put("fullName", fullName.trim())
                    put("role", role.code)
                    put("enc", encrypted)
                    put("lastUsedAt", System.currentTimeMillis())
                }
            )

            for (i in 0 until existing.length()) {
                val obj = existing.optJSONObject(i) ?: continue
                val objEmail = obj.optString("email").trim().lowercase()
                if (objEmail.isNotBlank() && objEmail != cleanEmail && updated.length() < MAX_SAVED_ACCOUNTS) {
                    updated.put(obj)
                }
            }

            prefs.edit().putString(KEY_ACCOUNTS, updated.toString()).apply()
            _savedAccounts.value = loadAccountSummaries()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save encrypted login entry: ${e.message}")
        }
    }

    fun updatePasswordIfSaved(email: String, newPassword: String) {
        val cleanEmail = email.trim().lowercase()
        val existing = readRawArray()
        for (i in 0 until existing.length()) {
            val obj = existing.optJSONObject(i) ?: continue
            if (obj.optString("email").trim().lowercase() == cleanEmail) {
                saveAccount(
                    email = cleanEmail,
                    password = newPassword,
                    fullName = obj.optString("fullName"),
                    role = UserRole.fromCode(obj.optString("role"))
                )
                return
            }
        }
    }

    fun updateDisplayNameIfSaved(email: String, fullName: String, role: UserRole) {
        val cleanEmail = email.trim().lowercase()
        val cleanName = fullName.trim()
        if (cleanEmail.isBlank() || cleanName.isBlank()) return
        try {
            val existing = readRawArray()
            var changed = false
            for (i in 0 until existing.length()) {
                val obj = existing.optJSONObject(i) ?: continue
                if (obj.optString("email").trim().lowercase() == cleanEmail) {
                    obj.put("fullName", cleanName)
                    obj.put("role", role.code)
                    changed = true
                    break
                }
            }
            if (changed) {
                prefs.edit().putString(KEY_ACCOUNTS, existing.toString()).apply()
                _savedAccounts.value = loadAccountSummaries()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update saved login display name: ${e.message}")
        }
    }

    fun getDecryptedPassword(email: String): String? {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank()) return null
        val existing = readRawArray()
        for (i in 0 until existing.length()) {
            val obj = existing.optJSONObject(i) ?: continue
            if (obj.optString("email").trim().lowercase() == cleanEmail) {
                val enc = obj.optString("enc")
                return if (enc.isNotBlank()) decrypt(enc) else null
            }
        }
        return null
    }

    fun getMostRecentCredentials(): Pair<String, String>? {
        val latest = _savedAccounts.value.firstOrNull() ?: return null
        val pass = getDecryptedPassword(latest.email) ?: return null
        return latest.email to pass
    }

    fun removeAccount(email: String) {
        val cleanEmail = email.trim().lowercase()
        val existing = readRawArray()
        val updated = JSONArray()
        for (i in 0 until existing.length()) {
            val obj = existing.optJSONObject(i) ?: continue
            if (obj.optString("email").trim().lowercase() != cleanEmail) {
                updated.put(obj)
            }
        }
        prefs.edit().putString(KEY_ACCOUNTS, updated.toString()).apply()
        _savedAccounts.value = loadAccountSummaries()
    }

    private fun loadAccountSummaries(): List<SavedLoginAccount> {
        val arr = readRawArray()
        val result = mutableListOf<SavedLoginAccount>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val email = obj.optString("email").trim().lowercase()
            val enc = obj.optString("enc")
            if (email.isBlank() || enc.isBlank()) continue
            result.add(
                SavedLoginAccount(
                    email = email,
                    fullName = obj.optString("fullName").ifBlank { email.substringBefore('@') },
                    role = UserRole.fromCode(obj.optString("role")),
                    lastUsedAt = obj.optLong("lastUsedAt", 0L)
                )
            )
        }
        return result.sortedByDescending { it.lastUsedAt }
    }

    private fun readRawArray(): JSONArray {
        val raw = prefs.getString(KEY_ACCOUNTS, null).orEmpty()
        if (raw.isBlank()) return JSONArray()
        return runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String? {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "$ivB64:$dataB64"
        } catch (e: Exception) {
            Log.w(TAG, "Encryption failed: ${e.message}")
            null
        }
    }

    private fun decrypt(payload: String): String? {
        val parts = payload.split(':')
        if (parts.size != 2) return null
        return try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Decryption failed: ${e.message}")
            null
        }
    }

    private companion object {
        const val TAG = "SavedLoginVault"
        const val PREFS_NAME = "dsaku_saved_login_vault"
        const val KEY_ACCOUNTS = "accounts_json"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "dsaku_guru_login_aes_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
        const val MAX_SAVED_ACCOUNTS = 5
    }
}
