package com.sebatech.tvlibre.data

/**
 * Parser simple de listas M3U extendidas (#EXTM3U / #EXTINF),
 * como las que publica iptv-org para cada país.
 *
 * Formato típico de una entrada:
 *
 * #EXTINF:-1 tvg-id="ElTrece.ar" tvg-logo="https://.../logo.png" group-title="Generalista",El Trece
 * https://stream-url-real.m3u8
 */
object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val nameRegex = Regex(""",(.*)$""")

    fun parse(raw: String, countryCode: String): List<Channel> {
        val lines = raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val channels = mutableListOf<Channel>()
        var pendingId = ""
        var pendingLogo: String? = null
        var pendingGroup: String? = null
        var pendingName = ""

        for (line in lines) {
            when {
                line.startsWith("#EXTINF") -> {
                    pendingId = attrRegex.findAll(line)
                        .firstOrNull { it.groupValues[1].equals("tvg-id", ignoreCase = true) }
                        ?.groupValues?.get(2) ?: ""
                    pendingLogo = attrRegex.findAll(line)
                        .firstOrNull { it.groupValues[1].equals("tvg-logo", ignoreCase = true) }
                        ?.groupValues?.get(2)
                    pendingGroup = attrRegex.findAll(line)
                        .firstOrNull { it.groupValues[1].equals("group-title", ignoreCase = true) }
                        ?.groupValues?.get(2)
                    // El nombre viene tras la última coma que sigue a un atributo entre comillas
                    // (los user-agent pueden traer comas, ej. "KHTML, like Gecko").
                    pendingName = if (line.contains("\","))
                        line.substringAfterLast("\",").trim()
                    else nameRegex.find(line)?.groupValues?.get(1)?.trim().orEmpty()
                }

                line.startsWith("#") -> {
                    // Otras directivas M3U (#EXTGRP, #EXTVLCOPT, etc.) se ignoran
                }

                else -> {
                    // Esta línea es la URL del stream
                    if (pendingName.isNotBlank()) {
                        channels.add(
                            Channel(
                                id = pendingId.ifBlank { pendingName },
                                name = pendingName,
                                logoUrl = pendingLogo,
                                group = pendingGroup,
                                streamUrl = line,
                                countryCode = countryCode
                            )
                        )
                    }
                    pendingId = ""
                    pendingLogo = null
                    pendingGroup = null
                    pendingName = ""
                }
            }
        }
        return channels
    }
                                  }
