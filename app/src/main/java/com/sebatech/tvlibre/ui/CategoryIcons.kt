package com.sebatech.tvlibre.ui

/**
 * Devuelve un emoji representativo según la categoría (group-title) del M3U.
 * Las categorías de iptv-org vienen en inglés, así que se matchea por eso.
 */
object CategoryIcons {

    private val rules: List<Pair<String, String>> = listOf(
        "sport" to "⚽",
        "news" to "📰",
        "movie" to "🎬",
        "cinema" to "🎬",
        "kids" to "🧸",
        "animat" to "🧸",
        "family" to "👨‍👩‍👧",
        "music" to "🎵",
        "document" to "🎥",
        "relig" to "🙏",
        "busin" to "💼",
        "weather" to "🌤️",
        "comedy" to "😂",
        "cultur" to "🎭",
        "auto" to "🚗",
        "outdoor" to "🏕️",
        "travel" to "🧭",
        "scien" to "🔬",
        "legislat" to "🏛️",
        "shop" to "🛍️",
        "classic" to "📼",
        "educat" to "🎓",
        "lifestyle" to "✨",
        "cooking" to "🍳",
        "food" to "🍳",
        "general" to "📺",
        "entertain" to "📺"
    )

    private const val DEFAULT_ICON = "📡"

    fun iconFor(category: String): String {
        val lower = category.lowercase()
        return rules.firstOrNull { (keyword, _) -> lower.contains(keyword) }?.second ?: DEFAULT_ICON
    }
}
