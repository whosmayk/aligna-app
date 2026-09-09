package com.aligna.health.i18n

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Locale

object LocaleManager {
    const val ES = "es"
    const val EN = "en"
    const val PT = "pt"

    val all = listOf(ES, EN, PT)

    /** Aplica el idioma guardado antes de inflar UI. Llamar en onCreate. */
    fun applySaved(activity: Activity, getLang: () -> String) {
        val lang = try { getLang() } catch (_: Exception) { ES }
        apply(activity, lang)
    }

    fun apply(context: Context, lang: String) {
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocale(locale)
            config.setLocales(android.os.LocaleList(locale))
        } else {
            @Suppress("DEPRECATION")
            config.locale = locale
        }
        @Suppress("DEPRECATION")
        context.resources.updateConfiguration(config, context.resources.displayMetrics)
    }

    fun recreate(activity: Activity) = activity.recreate()
}
