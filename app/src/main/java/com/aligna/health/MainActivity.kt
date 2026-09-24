package com.aligna.health

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.aligna.health.data.prefs.UiPrefs
import com.aligna.health.i18n.LocaleManager
import com.aligna.health.presentation.navigation.AlignaNavGraph
import com.aligna.health.presentation.theme.AlignaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Lectura síncrona en memoria (SharedPreferences): sin runBlocking ni riesgo ANR.
        val ui = UiPrefs(this)
        LocaleManager.apply(this, ui.getLang())
        val theme = ui.getTheme()
        super.onCreate(savedInstanceState)
        setContent {
            val systemDark = isSystemInDarkTheme()
            val dark = when (theme) {
                "light" -> false
                "dark" -> true
                else -> systemDark
            }
            // El modo recolorea en vivo (espejo síncrono en UiPrefs, sin DataStore).
            val modo by ui.modoUi.collectAsState(initial = ui.getModoUi())
            AlignaTheme(darkTheme = dark, modo = modo) {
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
