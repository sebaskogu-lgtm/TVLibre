package com.sebatech.tvlibre.data

import java.io.Serializable

/**
 * Representa un canal de TV abierta / IPTV legal.
 *
 * @param id identificador del canal (tvg-id), puede venir vacío
 * @param name nombre visible del canal
 * @param logoUrl url del logo (tvg-logo), puede ser null
 * @param group categoría o grupo dentro del país (ej: "Noticias", "Generalista")
 * @param streamUrl url del stream a reproducir (.m3u8, .ts, etc.)
 * @param countryCode código de país (AR, MX, CL, CO, US, IL)
 */
data class Channel(
    val id: String,
    val name: String,
    val logoUrl: String?,
    val group: String?,
    val streamUrl: String,
    val countryCode: String
) : Serializable

/**
 * Agrupa los canales de un país para mostrarlos como una fila en la pantalla principal.
 */
data class CountryRow(
    val countryCode: String,
    val countryName: String,
    val channels: List<Channel>
)
