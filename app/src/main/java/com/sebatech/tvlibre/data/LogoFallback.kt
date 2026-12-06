package com.sebatech.tvlibre.data

import android.util.JsonReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Completa los logos que faltan con la base pública de logos de iptv-org
 * (iptv-org.github.io/api/logos.json). Solo se descarga si algún canal no trae logo.
 */
object LogoFallback {

    private const val URL_LOGOS = "https://iptv-org.github.io/api/logos.json"

    private fun baseId(tvgId: String): String = tvgId.substringBefore('@').trim()

    fun fill(rows: List<CountryRow>): List<CountryRow> {
        val wanted = mutableSetOf<String>()
        rows.forEach { r ->
            r.channels.forEach { c ->
                if (c.logoUrl.isNullOrBlank() && c.id.isNotBlank()) wanted.add(baseId(c.id))
            }
        }
        if (wanted.isEmpty()) return rows
        val found = runCatching { download(wanted) }.getOrElse { emptyMap() }
        if (found.isEmpty()) return rows
        return rows.map { r ->
            r.copy(channels = r.channels.map { c ->
                if (c.logoUrl.isNullOrBlank() && c.id.isNotBlank()) {
                    val u = found[baseId(c.id)]
                    if (u != null) c.copy(logoUrl = u) else c
                } else c
            })
        }
    }

    private fun download(wanted: Set<String>): Map<String, String> {
        val conn = (URL(URL_LOGOS).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
        }
        val result = mutableMapOf<String, String>()
        try {
            JsonReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    var channel: String? = null
                    var url: String? = null
                    var format: String? = null
                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "channel" -> channel = reader.nextString()
                            "url" -> url = reader.nextString()
                            "format" -> format = if (reader.peek() == android.util.JsonToken.NULL) { reader.nextNull(); null } else reader.nextString()
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                    if (channel != null && url != null && channel in wanted &&
                        format != "SVG" && !url.endsWith(".svg", ignoreCase = true) &&
                        !result.containsKey(channel)
                    ) {
                        result[channel] = url
                    }
                }
                reader.endArray()
            }
        } finally {
            conn.disconnect()
        }
        return result
    }
}
