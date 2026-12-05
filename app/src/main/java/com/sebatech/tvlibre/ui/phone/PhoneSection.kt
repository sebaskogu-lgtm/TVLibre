package com.sebatech.tvlibre.ui.phone

import com.sebatech.tvlibre.data.Channel

/** Una sección de la pantalla principal del celular: ej. "Argentina · Sports". */
data class PhoneSection(
    val countryName: String,
    val title: String,
    val channels: List<Channel>
)
