package com.sebatech.tvlibre.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Descarga y arma las listas de canales por país.
 *
 * Fuente: iptv-org/iptv (https://github.com/iptv-org/iptv), un proyecto público
 * que cataloga únicamente streams que ya están publicados abiertamente en internet
 * (señales de TV abierta, canales gratuitos con publicidad, señales oficiales de
 * gobierno, etc). No aloja ni redistribuye contenido con copyright: solo apunta a
 * URLs que los propios canales ya transmiten gratis. Ante un reclamo de derechos,
 * el canal se retira de la lista.
 *
 * IMPORTANTE: esta app NO incluye ningún canal de pago ni contenido pirata.
 */
class ChannelRepository {

    data class CountryDef(val code: String, val displayName: String)

    companion object {
        // Países pedidos: Argentina, México, Chile, Colombia, Estados Unidos, Israel.
        // Códigos ISO de 2 letras usados por iptv-org.
        val COUNTRIES = listOf(
            CountryDef("ar", "Argentina"),
            CountryDef("mx", "México"),
            CountryDef("cl", "Chile"),
            CountryDef("co", "Colombia"),
            CountryDef("us", "Estados Unidos"),
            CountryDef("il", "Israel")
        )

        private const val BASE_URL = "https://iptv-org.github.io/iptv/countries/"
        private const val CACHE_MS = 10 * 60 * 1000L // 10 minutos

        @Volatile
        private var cachedRows: List<CountryRow>? = null

        @Volatile
        private var cachedAt: Long = 0L
    }

    suspend fun loadAllCountries(): List<CountryRow> = withContext(Dispatchers.IO) {
        val cached = cachedRows
        if (cached != null && System.currentTimeMillis() - cachedAt < CACHE_MS) {
            return@withContext cached
        }
        val fresh = fetchAll().let { runCatching { LogoFallback.fill(it) }.getOrDefault(it) }
        if (fresh.isNotEmpty()) {
            cachedRows = fresh
            cachedAt = System.currentTimeMillis()
        }
        fresh
    }

    private suspend fun fetchAll(): List<CountryRow> = withContext(Dispatchers.IO) {
        COUNTRIES.map { country ->
            async {
                val channels = runCatching { fetchCountry(country.code) }
                    .getOrElse { emptyList() }
                CountryRow(
                    countryCode = country.code,
                    countryName = country.displayName,
                    channels = channels
                )
            }
        }.awaitAll().filter { it.channels.isNotEmpty() }
    }

    private fun fetchCountry(code: String): List<Channel> {
        val url = URL(BASE_URL + "$code.m3u")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            requestMethod = "GET"
            instanceFollowRedirects = true
        }
        connection.connect()

        if (connection.responseCode !in 200..299) {
            connection.disconnect()
            return emptyList()
        }

        val text = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
            reader.readText()
        }
        connection.disconnect()

        return M3uParser.parse(text, code.uppercase())
    }
}
