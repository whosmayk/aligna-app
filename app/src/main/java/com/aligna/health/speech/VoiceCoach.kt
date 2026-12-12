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
                val es = t.setLanguage(Locale("es", "ES"))
                if (es == TextToSpeech.LANG_MISSING_DATA || es == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val def = t.setLanguage(Locale.getDefault())
                    if (def == TextToSpeech.LANG_MISSING_DATA || def == TextToSpeech.LANG_NOT_SUPPORTED) {
                        t.setLanguage(Locale.US)
                    }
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
