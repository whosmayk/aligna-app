package com.aligna.health.data.prefs

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Prefs UI síncronas (idioma/tema): SharedPreferences en memoria, sin runBlocking
 * en el hilo principal al arrancar (DataStore queda para el resto).
 */
@Singleton
class UiPrefs @Inject constructor(
    @ApplicationContext context: Context
) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("aligna_ui", Context.MODE_PRIVATE)

    private val _lang = MutableStateFlow(sp.getString("lang", "es") ?: "es")
    val lang: StateFlow<String> = _lang

    private val _theme = MutableStateFlow(sp.getString("theme", "system") ?: "system")
    val theme: StateFlow<String> = _theme

    // Espejo del modo (REHABILITACION/ENTRENAMIENTO/null): DataStore es el origen,
    // esto solo refleja su valor para lecturas síncronas y recoloreado en vivo.
    private val _modoUi = MutableStateFlow(sp.getString("modo_ui", null))
    val modoUi: StateFlow<String?> = _modoUi

    private val listener =
        SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            when (key) {
                "lang" -> _lang.value = p.getString("lang", "es") ?: "es"
                "theme" -> _theme.value = p.getString("theme", "system") ?: "system"
                "modo_ui" -> _modoUi.value = p.getString("modo_ui", null)
            }
        }

    init {
        sp.registerOnSharedPreferenceChangeListener(listener)
    }

    fun getLang(): String = sp.getString("lang", "es") ?: "es"
    fun getTheme(): String = sp.getString("theme", "system") ?: "system"
    fun getModoUi(): String? = sp.getString("modo_ui", null)
    fun getUpdatedAt(): Long = sp.getLong("ui_updated_at", 0L)

    fun setLang(l: String) {
        sp.edit().putString("lang", l).putLong("ui_updated_at", System.currentTimeMillis()).apply()
    }

    fun setTheme(t: String) {
        sp.edit().putString("theme", t).putLong("ui_updated_at", System.currentTimeMillis()).apply()
    }

    fun setModoUi(m: String?) {
        sp.edit().putString("modo_ui", m).apply()
    }

    fun clearAccountData() {
        sp.edit().remove("modo_ui").remove("ui_updated_at").apply()
    }

    fun applyFromSync(lang: String, theme: String, updatedAt: Long) {
        sp.edit()
            .putString("lang", lang)
            .putString("theme", theme)
            .putLong("ui_updated_at", updatedAt)
            .apply()
    }
}
