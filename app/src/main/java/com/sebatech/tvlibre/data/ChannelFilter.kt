package com.sebatech.tvlibre.data

/** Filtros combinables: país + categoría + subcategoría. null = sin filtrar. */
object ChannelFilter {

    /** Nombre de la subcategoría; si repite el de la categoría, se muestra como "Variado". */
    fun label(m: CategoryMapper.Mapped): String =
        if (m.subName == m.macroName) "Variado" else m.subName

    private fun rowsFor(rows: List<CountryRow>, country: String?) =
        if (country == null) rows else rows.filter { it.countryName == country }

    /** Subcategorías (subKey a nombre) disponibles para el país y la categoría elegidos. */
    fun subs(rows: List<CountryRow>, country: String?, macro: String?): List<Pair<String, String>> {
        if (macro == null) return emptyList()
        val found = linkedMapOf<String, String>()
        rowsFor(rows, country).forEach { row ->
            row.channels.forEach { ch ->
                CategoryMapper.mapGroup(ch.group)
                    .filter { it.macroKey == macro }
                    .forEach { found[it.subKey] = label(it) }
            }
        }
        // Una sola subcategoría solo repetiría la categoría: no se muestra la fila.
        if (found.size <= 1) return emptyList()
        return found.entries.sortedBy { it.value }.map { it.key to it.value }
    }

    /** Canales que cumplen todos los filtros, sin repetidos. */
    fun channels(rows: List<CountryRow>, country: String?, macro: String?, sub: String?): List<Channel> {
        val out = mutableListOf<Channel>()
        val seen = mutableSetOf<String>()
        rowsFor(rows, country).forEach { row ->
            row.channels.forEach { ch ->
                val ok = macro == null || CategoryMapper.mapGroup(ch.group).any {
                    it.macroKey == macro && (sub == null || it.subKey == sub)
                }
                if (ok && seen.add(ch.streamUrl)) out.add(ch)
            }
        }
        return out
    }
}
