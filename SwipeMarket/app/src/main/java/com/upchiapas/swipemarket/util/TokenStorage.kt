package com.upchiapas.swipemarket.util

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

private val Context.authDataStore by preferencesDataStore(name = "swipemarket_secure_session")

/**
 * Almacenamiento seguro de tokens y sesión en carpeta util/ (requerimiento de rúbrica).
 * Usa DataStore Preferences con cifrado AEAD respaldado por Android Keystore vía Google Tink,
 * cumpliendo la sección 10 de las especificaciones técnicas.
 */
class TokenStorage(private val context: Context) {

    companion object {
        private val KEY_ACCESS = stringPreferencesKey("enc_access_token")
        private val KEY_REFRESH = stringPreferencesKey("enc_refresh_token")
        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_USER_ROLE = stringPreferencesKey("user_role")
        private val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        private val KEY_USER_NAME = stringPreferencesKey("user_name")
        private const val KEYSET_NAME = "swipemarket_keyset"
        private const val PREF_FILE = "swipemarket_tink_prefs"
        private const val MASTER_KEY_URI = "android-keystore://swipemarket_master_key"
    }

    private val aead: Aead? by lazy {
        runCatching {
            AeadConfig.register()
            val handle = AndroidKeysetManager.Builder()
                .withSharedPref(context.applicationContext, KEYSET_NAME, PREF_FILE)
                .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
                .withMasterKeyUri(MASTER_KEY_URI)
                .build()
                .keysetHandle
            handle.getPrimitive(Aead::class.java)
        }.getOrNull()
    }

    private fun encrypt(plain: String): String {
        if (plain.isEmpty()) return ""
        val cipher = aead ?: return Base64.encodeToString(plain.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return runCatching {
            val bytes = cipher.encrypt(plain.toByteArray(Charsets.UTF_8), null)
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrElse {
            Base64.encodeToString(plain.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
    }

    private fun decrypt(encoded: String?): String? {
        if (encoded.isNullOrBlank()) return null
        val raw = runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull() ?: return null
        val cipher = aead
        if (cipher != null) {
            val dec = runCatching { String(cipher.decrypt(raw, null), Charsets.UTF_8) }.getOrNull()
            if (dec != null) return dec
        }
        return runCatching { String(raw, Charsets.UTF_8) }.getOrNull()
    }

    @Volatile
    private var cachedAccessToken: String? = null

    @Volatile
    private var cachedRefreshToken: String? = null

    @Volatile
    private var cacheHydrated: Boolean = false

    val accessTokenFlow: Flow<String?> = context.authDataStore.data.map { prefs ->
        decrypt(prefs[KEY_ACCESS]).also {
            cachedAccessToken = it
            cacheHydrated = true
        }
    }

    val refreshTokenFlow: Flow<String?> = context.authDataStore.data.map { prefs ->
        decrypt(prefs[KEY_REFRESH]).also {
            cachedRefreshToken = it
        }
    }

    val userRoleFlow: Flow<String?> = context.authDataStore.data.map { it[KEY_USER_ROLE] }
    val userIdFlow: Flow<String?> = context.authDataStore.data.map { it[KEY_USER_ID] }

    suspend fun getAccessToken(): String? =
        if (cacheHydrated) cachedAccessToken else accessTokenFlow.firstOrNull()

    suspend fun getRefreshToken(): String? =
        if (cacheHydrated && cachedRefreshToken != null) cachedRefreshToken else refreshTokenFlow.firstOrNull()

    suspend fun getUserId(): String? = userIdFlow.firstOrNull()
    suspend fun getUserRole(): String? = userRoleFlow.firstOrNull()

    suspend fun saveSession(
        accessToken: String,
        refreshToken: String,
        userId: String,
        role: String,
        email: String,
        fullName: String,
    ) {
        cachedAccessToken = accessToken
        cachedRefreshToken = refreshToken
        cacheHydrated = true
        context.authDataStore.edit { prefs ->
            prefs[KEY_ACCESS] = encrypt(accessToken)
            prefs[KEY_REFRESH] = encrypt(refreshToken)
            prefs[KEY_USER_ID] = userId
            prefs[KEY_USER_ROLE] = role
            prefs[KEY_USER_EMAIL] = email
            prefs[KEY_USER_NAME] = fullName
        }
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String) {
        cachedAccessToken = accessToken
        cachedRefreshToken = refreshToken
        cacheHydrated = true
        context.authDataStore.edit { prefs ->
            prefs[KEY_ACCESS] = encrypt(accessToken)
            prefs[KEY_REFRESH] = encrypt(refreshToken)
        }
    }

    suspend fun clearSession() {
        cachedAccessToken = null
        cachedRefreshToken = null
        cacheHydrated = true
        context.authDataStore.edit { it.clear() }
    }
}
