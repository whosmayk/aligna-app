package com.aligna.health

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.datastore.preferences.core.stringPreferencesKey
import com.aligna.health.i18n.LocaleManager
import com.aligna.health.presentation.navigation.AlignaNavGraph
import com.aligna.health.presentation.theme.AlignaTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    fun currentLang(): String = runBlocking {
        (application as AlignaApp).prefsStore.data.map { it[stringPreferencesKey("lang")] ?: "es" }.first()
    }

    private fun currentTheme(): String = runBlocking {
        (application as AlignaApp).prefsStore.data.map { it[stringPreferencesKey("theme")] ?: "system" }.first()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        LocaleManager.applySaved(this) { currentLang() }
        super.onCreate(savedInstanceState)
        setContent {
            val systemDark = isSystemInDarkTheme()
            val dark = when (currentTheme()) {
                "light" -> false
                "dark" -> true
                else -> systemDark
            }
            AlignaTheme(darkTheme = dark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AlignaNavGraph()
                }
            }
        }
    }
}
