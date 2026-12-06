package com.sebatech.tvlibre.data

/**
 * Traduce el group-title del M3U (categorías oficiales de iptv-org, en inglés,
 * a veces varias separadas por ";") a una jerarquía de dos niveles en español:
 * macrocategoría ("Infantil") y subcategoría ("Animación").
 */
object CategoryMapper {

    data class Mapped(val macroKey: String, val macroName: String, val subKey: String, val subName: String)

    private data class SubDef(val macroKey: String, val subName: String)

    private val macroNames = linkedMapOf(
        "deportes" to "Deportes",
        "noticias" to "Noticias",
        "cine" to "Cine y series",
        "entretenimiento" to "Entretenimiento",
        "infantil" to "Infantil",
        "musica" to "Música",
        "cultura" to "Cultura",
        "vida" to "Vida",
        "otros" to "Otros"
    )

    private val subTable = mapOf(
        "sports" to SubDef("deportes", "Deportes"),
        "news" to SubDef("noticias", "Noticias"),
        "business" to SubDef("noticias", "Negocios"),
        "legislative" to SubDef("noticias", "Legislativo"),
        "movies" to SubDef("cine", "Películas"),
        "series" to SubDef("cine", "Series"),
        "classic" to SubDef("cine", "Clásicos"),
        "entertainment" to SubDef("entretenimiento", "Entretenimiento"),
        "general" to SubDef("entretenimiento", "General"),
        "comedy" to SubDef("entretenimiento", "Comedia"),
        "kids" to SubDef("infantil", "Infantil"),
        "animation" to SubDef("infantil", "Animación"),
        "family" to SubDef("infantil", "Familia"),
        "music" to SubDef("musica", "Música"),
        "documentary" to SubDef("cultura", "Documentales"),
        "culture" to SubDef("cultura", "Cultura"),
        "education" to SubDef("cultura", "Educación"),
        "science" to SubDef("cultura", "Ciencia"),
        "religious" to SubDef("cultura", "Religión"),
        "weather" to SubDef("cultura", "Clima"),
        "lifestyle" to SubDef("vida", "Estilo de vida"),
        "cooking" to SubDef("vida", "Cocina"),
        "travel" to SubDef("vida", "Viajes"),
        "outdoor" to SubDef("vida", "Aire libre"),
        "auto" to SubDef("vida", "Autos"),
        "shop" to SubDef("vida", "Compras"),
        "relax" to SubDef("vida", "Relax")
    )

    private val OTHER = Mapped("otros", "Otros", "otros", "Otros")

    /** Devuelve las categorías de un canal; un canal puede quedar en más de una. */
    fun mapGroup(group: String?): List<Mapped> {
        if (group.isNullOrBlank()) return listOf(OTHER)
        val tokens = group.split(';')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() && it != "undefined" && it != "xxx" }
        if (tokens.isEmpty()) return listOf(OTHER)
        val seen = mutableSetOf<String>()
        val result = mutableListOf<Mapped>()
        for (token in tokens) {
            val def = subTable[token] ?: continue
            if (seen.add(def.macroKey + "/" + def.subName)) {
                result.add(
                    Mapped(
                        macroKey = def.macroKey,
                        macroName = macroNames.getValue(def.macroKey),
                        subKey = def.macroKey + "/" + token,
                        subName = def.subName
                    )
                )
            }
        }
        return if (result.isEmpty()) listOf(OTHER) else result
    }

    /** Orden fijo de las macrocategorías para chips y filtros. */
    fun orderedMacros(keys: Set<String>): List<Pair<String, String>> {
        val ordered = mutableListOf<Pair<String, String>>()
        for ((key, name) in macroNames) {
            if (key in keys) ordered.add(key to name)
        }
        return ordered
    }
}
