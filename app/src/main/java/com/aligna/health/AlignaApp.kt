package com.aligna.health

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.HiltAndroidApp

private val Context.appPrefs by preferencesDataStore(name = "aligna_prefs")

@HiltAndroidApp
class AlignaApp : Application() {
    val prefsStore: DataStore<Preferences> get() = applicationContext.appPrefs
}
