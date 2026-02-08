package com.craftifyer.bot.utils

object ItemNameNormalizer {
    fun normalize(itemName: String): String {
        return itemName
            .lowercase()
            .trim()
            .replace(" ", "_")
            .replace("-", "_")
            .split("_")
            .joinToString("_") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
    }

    fun generateVariants(itemName: String): List<String> {
        return listOf(
            itemName,
            itemName.replace(" ", "_"),
            itemName.replace("_", " "),
            normalize(itemName)
        ).distinct()
    }

    fun getCacheKey(itemName: String, isRussian: Boolean): String {
        val normalized = normalize(itemName).lowercase()
        val langPrefix = if (isRussian) "ru" else "en"
        return "${langPrefix}_$normalized"
    }
}
