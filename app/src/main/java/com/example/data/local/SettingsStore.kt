package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.util.SecurityHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vexoraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vexora_settings",
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val AUTO_REFRESH_SEC = intPreferencesKey("auto_refresh_sec")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val FEATURED_MATCH_ID = stringPreferencesKey("featured_match_id")
        val LAST_M3U_URL = stringPreferencesKey("last_m3u_url")
        val ADMIN_PIN_SALT = stringPreferencesKey("admin_pin_salt")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val ADMIN_FAILED_ATTEMPTS = intPreferencesKey("admin_failed_attempts")
        val ADMIN_LOCK_UNTIL_MS = longPreferencesKey("admin_lock_until_ms")
    }

    val settingsFlow: Flow<AppSettings> = context.vexoraDataStore.data.map { prefs ->
        AppSettings(
            timezoneId = prefs[Keys.TIMEZONE_ID] ?: "AUTO",
            autoRefreshSeconds = prefs[Keys.AUTO_REFRESH_SEC] ?: 60,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            featuredMatchId = prefs[Keys.FEATURED_MATCH_ID],
            lastM3uUrl = prefs[Keys.LAST_M3U_URL].takeUnless { it.isNullOrBlank() } ?: DEFAULT_SPORTS_M3U_URL,
            hasAdminPin = !prefs[Keys.ADMIN_PIN_HASH].isNullOrBlank(),
        )
    }

    suspend fun setTimezone(tzId: String) {
        context.vexoraDataStore.edit { it[Keys.TIMEZONE_ID] = tzId }
    }

    suspend fun setAutoRefreshSeconds(seconds: Int) {
        context.vexoraDataStore.edit { it[Keys.AUTO_REFRESH_SEC] = seconds }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.vexoraDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setFeaturedMatchId(matchId: String?) {
        context.vexoraDataStore.edit { prefs ->
            if (matchId.isNullOrBlank()) prefs.remove(Keys.FEATURED_MATCH_ID)
            else prefs[Keys.FEATURED_MATCH_ID] = matchId
        }
    }

    suspend fun setLastM3uUrl(url: String) {
        context.vexoraDataStore.edit { it[Keys.LAST_M3U_URL] = url.trim().take(512) }
    }

    suspend fun setupAdminPin(pin: String) {
        val salt = SecurityHelper.generateSalt()
        val hash = SecurityHelper.hashPin(pin, salt)
        context.vexoraDataStore.edit { prefs ->
            prefs[Keys.ADMIN_PIN_SALT] = salt
            prefs[Keys.ADMIN_PIN_HASH] = hash
            prefs[Keys.ADMIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.ADMIN_LOCK_UNTIL_MS] = 0L
        }
    }

    suspend fun verifyAdminPin(pin: String): PinVerifyResult {
        val prefs = context.vexoraDataStore.data.first()
        val lockUntil = prefs[Keys.ADMIN_LOCK_UNTIL_MS] ?: 0L
        val now = System.currentTimeMillis()
        if (now < lockUntil) {
            return PinVerifyResult.LockedOut(((lockUntil - now) / 1000L).coerceAtLeast(1L))
        }
        val salt = prefs[Keys.ADMIN_PIN_SALT].orEmpty()
        val hash = prefs[Keys.ADMIN_PIN_HASH].orEmpty()
        if (salt.isBlank() || hash.isBlank()) {
            return PinVerifyResult.NotConfigured
        }
        return if (SecurityHelper.verifyPin(pin, salt, hash)) {
            context.vexoraDataStore.edit {
                it[Keys.ADMIN_FAILED_ATTEMPTS] = 0
                it[Keys.ADMIN_LOCK_UNTIL_MS] = 0L
            }
            PinVerifyResult.Success
        } else {
            val attempts = (prefs[Keys.ADMIN_FAILED_ATTEMPTS] ?: 0) + 1
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                val until = now + LOCKOUT_DURATION_MS
                context.vexoraDataStore.edit {
                    it[Keys.ADMIN_FAILED_ATTEMPTS] = 0
                    it[Keys.ADMIN_LOCK_UNTIL_MS] = until
                }
                PinVerifyResult.LockedOut(LOCKOUT_DURATION_MS / 1000L)
            } else {
                context.vexoraDataStore.edit {
                    it[Keys.ADMIN_FAILED_ATTEMPTS] = attempts
                }
                PinVerifyResult.Invalid(MAX_FAILED_ATTEMPTS - attempts)
            }
        }
    }

    suspend fun clearAdminPin() {
        context.vexoraDataStore.edit { prefs ->
            prefs.remove(Keys.ADMIN_PIN_SALT)
            prefs.remove(Keys.ADMIN_PIN_HASH)
            prefs[Keys.ADMIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.ADMIN_LOCK_UNTIL_MS] = 0L
        }
    }

    companion object {
        const val DEFAULT_SPORTS_M3U_URL = "https://iptv-org.github.io/iptv/categories/sports.m3u"
        const val DEFAULT_GT_M3U_URL = "https://iptv-org.github.io/iptv/countries/gt.m3u"
        const val DEFAULT_MX_M3U_URL = "https://iptv-org.github.io/iptv/countries/mx.m3u"
        const val DEFAULT_LATAM_M3U_URL = "https://iptv-org.github.io/iptv/regions/latam.m3u"
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 60_000L
    }
}

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data object NotConfigured : PinVerifyResult
    data class Invalid(val remainingAttempts: Int) : PinVerifyResult
    data class LockedOut(val secondsRemaining: Long) : PinVerifyResult
}
