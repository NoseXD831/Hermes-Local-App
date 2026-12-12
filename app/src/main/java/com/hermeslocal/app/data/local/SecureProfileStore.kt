package com.hermeslocal.app.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.hermeslocal.app.data.model.ConnectionProfile
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Guarda los perfiles de conexión (host, puertos, flags) cifrados con AES-256-GCM vía
 * Jetpack Security. Ninguna credencial se guarda en texto plano ni se sube al repo
 * (ver ARCHITECTURE.md §5 y §7). Hoy el único "secreto" real es el host de la LAN del
 * usuario, pero el mecanismo queda listo para cuando se añada token de autenticación
 * del dashboard.
 */
class SecureProfileStore(context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private val prefs: SharedPreferences = run {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun saveProfile(profile: ConnectionProfile) {
        prefs.edit()
            .putString(KEY_PREFIX_PROFILE + profile.id, json.encodeToString(profile))
            .apply()
    }

    fun loadProfile(id: String): ConnectionProfile? =
        prefs.getString(KEY_PREFIX_PROFILE + id, null)
            ?.let { runCatching { json.decodeFromString<ConnectionProfile>(it) }.getOrNull() }

    fun loadAllProfiles(): List<ConnectionProfile> =
        prefs.all.keys
            .filter { it.startsWith(KEY_PREFIX_PROFILE) }
            .mapNotNull { key -> prefs.getString(key, null) }
            .mapNotNull { raw -> runCatching { json.decodeFromString<ConnectionProfile>(raw) }.getOrNull() }

    fun deleteProfile(id: String) {
        prefs.edit().remove(KEY_PREFIX_PROFILE + id).apply()
    }

    fun setActiveProfileId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_PROFILE_ID, id).apply()
    }

    fun getActiveProfileId(): String? = prefs.getString(KEY_ACTIVE_PROFILE_ID, null)

    private companion object {
        const val PREFS_FILE_NAME = "hermes_local_secure_prefs"
        const val KEY_PREFIX_PROFILE = "profile_"
        const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
    }
}
