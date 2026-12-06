package com.sebatech.tvlibre.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Recuerda qué streams fallaron recientemente, para atenuar esas tarjetas
 * y mostrar la marca "Sin señal". Se limpia solo: un canal que vuelve a
 * reproducir bien sale de la lista.
 */
object FailedChannelStore {

    private const val PREFS = "fritv_failed_channels"
    private const val KEY_URLS = "urls"
    private const val MAX_ENTRIES = 500

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    fun markFailed(streamUrl: String) {
        if (!::prefs.isInitialized) return
        val set = prefs.getStringSet(KEY_URLS, emptySet())!!.toMutableSet()
        if (set.size >= MAX_ENTRIES) set.clear()
        set.add(streamUrl)
        prefs.edit().putStringSet(KEY_URLS, set).apply()
    }

    fun markOk(streamUrl: String) {
        if (!::prefs.isInitialized) return
        val set = prefs.getStringSet(KEY_URLS, emptySet())!!.toMutableSet()
        if (set.remove(streamUrl)) {
            prefs.edit().putStringSet(KEY_URLS, set).apply()
        }
    }

    fun isFailed(streamUrl: String): Boolean {
        if (!::prefs.isInitialized) return false
        return prefs.getStringSet(KEY_URLS, emptySet())!!.contains(streamUrl)
    }
}
