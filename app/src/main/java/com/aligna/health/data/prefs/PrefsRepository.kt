package com.aligna.health.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton
import androidx.datastore.preferences.core.Preferences

@Singleton
class PrefsRepository @Inject constructor(
    private val store: DataStore<Preferences>,
    private val ui: UiPrefs
) {
    private object K {
        val MODO = stringPreferencesKey("modo")
        val DISCLAIMER = booleanPreferencesKey("disclaimer_ok")
        val DEGRADED = booleanPreferencesKey("degraded_mode")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_ON = booleanPreferencesKey("reminder_on")
        val REST_SECS = intPreferencesKey("rest_secs")
        val SESSION_USER = stringPreferencesKey("session_user")
        val LAST_USER = stringPreferencesKey("last_user")
        val SESSION_LABEL = stringPreferencesKey("session_label")
        val SETTINGS_UPDATED = longPreferencesKey("settings_updated_at")
        val ONBOARDING_COMPLETED_UID = stringPreferencesKey("onboarding_completed_uid")
    }

    val modo: Flow<String?> = store.data.map { it[K.MODO] }
    val sessionUser: Flow<String?> = store.data.map { it[K.SESSION_USER] }
    val lastUser: Flow<String?> = store.data.map { it[K.LAST_USER] }
    val sessionLabel: Flow<String?> = store.data.map { it[K.SESSION_LABEL] }
    val onboardingCompletedUid: Flow<String?> = store.data.map { it[K.ONBOARDING_COMPLETED_UID] }
    val disclaimerOk: Flow<Boolean> = store.data.map { it[K.DISCLAIMER] == true }
    val degraded: Flow<Boolean> = store.data.map { it[K.DEGRADED] == true }
    val reminderHour: Flow<Int> = store.data.map { it[K.REMINDER_HOUR] ?: 9 }
    val reminderOn: Flow<Boolean> = store.data.map { it[K.REMINDER_ON] == true }
    val restSecs: Flow<Int> = store.data.map { it[K.REST_SECS] ?: 60 }

    suspend fun setModo(m: String) {
        store.edit { it[K.MODO] = m; it[K.SETTINGS_UPDATED] = System.currentTimeMillis() }
        // Espejo síncrono para el tema dual (MainActivity recolorea en vivo).
        ui.setModoUi(m)
    }
    suspend fun setSession(user: String?, label: String? = null) = store.edit {
        if (user == null) {
            it.remove(K.SESSION_USER)
            it.remove(K.SESSION_LABEL)
        }
        else {
            it[K.SESSION_USER] = user
            it[K.LAST_USER] = user
            if (label != null) it[K.SESSION_LABEL] = label
        }
    }
    suspend fun needsAccountOnboarding(uid: String): Boolean =
        store.data.first()[K.ONBOARDING_COMPLETED_UID] != uid
    suspend fun markAccountOnboardingComplete(uid: String) = store.edit {
        it[K.ONBOARDING_COMPLETED_UID] = uid
    }
    suspend fun setDisclaimerOk() = store.edit { it[K.DISCLAIMER] = true }
    suspend fun setDegraded(v: Boolean) = store.edit { it[K.DEGRADED] = v }
    suspend fun setReminder(on: Boolean, hour: Int) = store.edit {
        it[K.REMINDER_ON] = on
        it[K.REMINDER_HOUR] = hour
    }
    suspend fun setRestSecs(secs: Int) = store.edit {
        it[K.REST_SECS] = secs.coerceIn(15, 600)
        it[K.SETTINGS_UPDATED] = System.currentTimeMillis()
    }

    /** Tras borrar la cuenta. Idioma y tema del teléfono se conservan (no identifican a nadie). */
    suspend fun clearAccountData() {
        store.edit { it.clear() }
        ui.clearAccountData()
    }

    data class AccountSettings(
        val mode: String?, val restSecs: Int, val language: String, val theme: String, val updatedAt: Long
    )

    suspend fun accountSettings(): AccountSettings {
        val p = store.data.first()
        return AccountSettings(
            p[K.MODO], p[K.REST_SECS] ?: 60, ui.getLang(), ui.getTheme(),
            maxOf(p[K.SETTINGS_UPDATED] ?: 0L, ui.getUpdatedAt())
        )
    }

    suspend fun applyAccountSettings(value: AccountSettings) {
        store.edit {
            value.mode?.let { mode -> it[K.MODO] = mode }
            it[K.REST_SECS] = value.restSecs.coerceIn(15, 600)
            it[K.SETTINGS_UPDATED] = value.updatedAt
        }
        ui.setModoUi(value.mode)
        ui.applyFromSync(value.language, value.theme, value.updatedAt)
    }

    suspend fun setSyncedMode(mode: String?) {
        store.edit {
            if (mode == null) it.remove(K.MODO) else it[K.MODO] = mode
        }
        ui.setModoUi(mode)
    }
}
