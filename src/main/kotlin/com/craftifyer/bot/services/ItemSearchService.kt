package com.craftifyer.bot.services

import com.craftifyer.bot.utils.LanguageDetector
import org.apache.commons.text.similarity.LevenshteinDistance
import org.slf4j.LoggerFactory

data class SearchResult(
    val itemName: String,
    val similarity: Double,
    val distance: Int
)

class ItemSearchService(
    private val itemDatabase: ItemDatabase = ItemDatabase()
) {
    private val logger = LoggerFactory.getLogger(ItemSearchService::class.java)
    private val levenshteinDistance = LevenshteinDistance()
    private val maxDistanceThreshold = 3

    fun findBestMatch(query: String, limit: Int = 5): List<SearchResult> {
        val normalizedQuery = query.lowercase().trim()
        val isRussian = LanguageDetector.isRussian(query)
        val items = itemDatabase.getItems(isRussian)

        if (items.isEmpty()) {
            logger.warn("Item database is empty for language: ${if (isRussian) "ru" else "en"}")
            return emptyList()
        }

        logger.info("Searching in ${items.size} items for query: '$query'")

        val results = items.map { item ->
            val itemLower = item.lowercase()
            val distance = levenshteinDistance.apply(normalizedQuery, itemLower)
            val maxLength = maxOf(normalizedQuery.length, itemLower.length)
            
            // Improved similarity formula for short words
            val similarity = if (maxLength > 0) {
                if (normalizedQuery.length <= 5) {
                    // For short words, use a more precise formula
                    // If distance is small relative to length, high similarity
                    when {
                        distance == 0 -> 1.0
                        distance == 1 && maxLength >= 4 -> 0.8 // One error in 4+ character word
                        distance == 1 && maxLength == 3 -> 0.7
                        distance == 2 && maxLength >= 5 -> 0.6
                        else -> 1.0 - (distance.toDouble() / maxLength * 1.5).coerceAtMost(1.0)
                    }
                } else {
                    1.0 - (distance.toDouble() / maxLength)
                }
            } else {
                1.0
            }
            SearchResult(item, similarity, distance)
        }
            .filter { result ->
                // Very lenient filter for short words - accept all with distance <= 2-3
                val distanceThreshold = if (normalizedQuery.length <= 5) {
                    // For short words, accept distance up to 2-3
                    if (normalizedQuery.length <= 4) 2 else 3
                } else {
                    maxDistanceThreshold
                }
                result.distance <= distanceThreshold || result.similarity >= 0.3
            }
            .sortedByDescending { result -> result.similarity }
            .take(limit)

        if (results.isNotEmpty()) {
            logger.info("Found ${results.size} matches for query: '$query'. Best: '${results.first().itemName}' (similarity: ${results.first().similarity}, distance: ${results.first().distance})")
            // Log top 3 for debugging
            results.take(3).forEachIndexed { index, result ->
                logger.info("  Match ${index + 1}: '${result.itemName}' (similarity: ${result.similarity}, distance: ${result.distance})")
            }
        } else {
            logger.warn("No matches found for query: '$query'")
        }
        
        return results
    }

    fun findExactMatch(query: String): String? {
        val normalizedQuery = query.lowercase().trim()
        val isRussian = LanguageDetector.isRussian(query)
        val items = itemDatabase.getItems(isRussian)

        return items.firstOrNull { it.lowercase() == normalizedQuery }
    }
}
