package com.aligna.health.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import androidx.datastore.preferences.core.Preferences

@Singleton
class PrefsRepository @Inject constructor(
    private val store: DataStore<Preferences>
) {
    private object K {
        val MODO = stringPreferencesKey("modo")
        val DISCLAIMER = booleanPreferencesKey("disclaimer_ok")
        val DEGRADED = booleanPreferencesKey("degraded_mode")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_ON = booleanPreferencesKey("reminder_on")
        val LANG = stringPreferencesKey("lang")
        val THEME = stringPreferencesKey("theme")
        val SESSION_USER = stringPreferencesKey("session_user")
        val LAST_USER = stringPreferencesKey("last_user")
    }

    val modo: Flow<String?> = store.data.map { it[K.MODO] }
    val lang: Flow<String> = store.data.map { it[K.LANG] ?: "es" }
    val theme: Flow<String> = store.data.map { it[K.THEME] ?: "system" }
    val sessionUser: Flow<String?> = store.data.map { it[K.SESSION_USER] }
    val lastUser: Flow<String?> = store.data.map { it[K.LAST_USER] }
    val disclaimerOk: Flow<Boolean> = store.data.map { it[K.DISCLAIMER] == true }
    val degraded: Flow<Boolean> = store.data.map { it[K.DEGRADED] == true }
    val reminderHour: Flow<Int> = store.data.map { it[K.REMINDER_HOUR] ?: 9 }
    val reminderOn: Flow<Boolean> = store.data.map { it[K.REMINDER_ON] == true }

    suspend fun setModo(m: String) = store.edit { it[K.MODO] = m }
    suspend fun setLang(l: String) = store.edit { it[K.LANG] = l }
    suspend fun setTheme(t: String) = store.edit { it[K.THEME] = t }
    suspend fun setSession(user: String?) = store.edit {
        if (user == null) it.remove(K.SESSION_USER)
        else {
            it[K.SESSION_USER] = user
            it[K.LAST_USER] = user
        }
    }
    suspend fun setDisclaimerOk() = store.edit { it[K.DISCLAIMER] = true }
    suspend fun setDegraded(v: Boolean) = store.edit { it[K.DEGRADED] = v }
    suspend fun setReminder(on: Boolean, hour: Int) = store.edit {
        it[K.REMINDER_ON] = on
        it[K.REMINDER_HOUR] = hour
    }
}
