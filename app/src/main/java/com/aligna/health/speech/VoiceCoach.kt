package com.aligna.health.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Fase 3: feedback por voz con TextToSpeech nativo (sin dependencias, funciona offline
 * con el motor del sistema). Throttle por mensaje para no spamear al usuario.
 */
class VoiceCoach(context: Context) {
    private val appCtx = context.applicationContext
    private val appLanguage = context.resources.configuration.locales[0].language.lowercase(Locale.ROOT)
    private var tts: TextToSpeech? = null
    private var ready = false
    private val lastSpoken = mutableMapOf<String, Long>()
    private var lastAny = 0L

    /** null = comprobando, true = motor disponible, false = sin motor TTS en el dispositivo. */
    private val _engineOk = kotlinx.coroutines.flow.MutableStateFlow<Boolean?>(null)
    val engineOk: kotlinx.coroutines.flow.StateFlow<Boolean?> = _engineOk

    var enabled: Boolean = true

    fun start() {
        if (tts != null) return
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val t = tts ?: run { _engineOk.value = false; return@TextToSpeech }
                if (!selectAppLanguage(t)) {
                    ready = false
                    _engineOk.value = false
                    return@TextToSpeech
                }
                t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) { }
                    override fun onDone(id: String?) { }
                    override fun onError(id: String?) { }
                })
                ready = true
                _engineOk.value = true
            } else {
                _engineOk.value = false
            }
        }
    }

    /** Nunca cambia a una voz de otro idioma si el motor carece de la voz seleccionada. */
    private fun selectAppLanguage(engine: TextToSpeech): Boolean {
        val preferred = when (appLanguage) {
            "es" -> listOf(Locale("es", "ES"), Locale("es", "MX"))
            "en" -> listOf(Locale("en", "US"), Locale.UK)
            "pt" -> listOf(Locale("pt", "BR"), Locale("pt", "PT"))
            else -> listOf(Locale.forLanguageTag(appLanguage))
        }
        val installed = engine.availableLanguages.orEmpty()
            .filter { it.language.equals(appLanguage, ignoreCase = true) }
            .sortedBy { it.toLanguageTag() }
        return (preferred + installed).distinct().any { locale ->
            engine.setLanguage(locale) >= TextToSpeech.LANG_AVAILABLE
        }
    }

    /**
     * Dice [text] si pasó [minIntervalMs] desde la última vez que se dijo [key]
     * y han pasado al menos 1.5 s desde cualquier otro aviso.
     */
    fun say(text: String, key: String = text, minIntervalMs: Long = 4_000, flush: Boolean = false) {
        if (!enabled || !ready) return
        val now = System.currentTimeMillis()
        if (now - (lastSpoken[key] ?: 0) < minIntervalMs) return
        if (now - lastAny < 1500) return
        lastSpoken[key] = now
        lastAny = now
        tts?.speak(text, if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, key + now)
    }

    fun stop() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) { }
        tts = null
        ready = false
    }
}
