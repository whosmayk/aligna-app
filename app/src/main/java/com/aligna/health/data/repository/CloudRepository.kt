package com.aligna.health.data.repository

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * Repositorio nube (Fase rúbrica, modo híbrido).
 * Hoy: outbox local persistente. Al agregar google-services.json se sincroniza
 * a Firestore (colecciones: mensajes, valoraciones, perfiles) sin tocar Room/salud.
 */
class CloudRepository(private val ctx: Context) {
    private fun prefs() = ctx.getSharedPreferences("aligna_cloud", Context.MODE_PRIVATE)

    suspend fun saveMessage(text: String) = withContext(Dispatchers.IO) {
        val arr = JSONArray(prefs().getString("outbox_msg", "[]"))
        arr.put(System.currentTimeMillis().toString() + "|" + text)
        prefs().edit().putString("outbox_msg", arr.toString()).apply()
    }

    suspend fun saveRating(stars: Int) = withContext(Dispatchers.IO) {
        prefs().edit().putInt("rating", stars).apply()
        val arr = JSONArray(prefs().getString("outbox_rate", "[]"))
        arr.put(System.currentTimeMillis().toString() + "|" + stars)
        prefs().edit().putString("outbox_rate", arr.toString()).apply()
    }

    fun localRating(): Int = prefs().getInt("rating", 0)

    companion object {
        const val COLLECTION_MESSAGES = "mensajes_contacto"
        const val COLLECTION_RATINGS = "valoraciones"
        const val COLLECTION_PROFILES = "perfiles"
    }
}
