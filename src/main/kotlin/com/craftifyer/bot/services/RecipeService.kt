package com.craftifyer.bot.services

import com.craftifyer.bot.utils.ItemNameNormalizer
import com.craftifyer.bot.utils.LanguageDetector
import org.slf4j.LoggerFactory
import java.io.File

class RecipeService(
    private val cacheService: CacheService = CacheService(),
    private val wikiScraper: WikiScraper = WikiScraper(),
    private val itemSearchService: ItemSearchService = ItemSearchService()
) {
    private val logger = LoggerFactory.getLogger(RecipeService::class.java)

    fun getRecipeImageFile(itemName: String): File? {
        var searchItemName = itemSearchService.findExactMatch(itemName)
        if (searchItemName == null) {
            logger.info("No exact match for '$itemName', searching for similar items...")
            val bestMatch = itemSearchService.findBestMatch(itemName, limit = 1).firstOrNull()
            if (bestMatch != null) {
                // More lenient threshold for short words (<=5)
                val similarityThreshold = if (itemName.length <= 5) 0.5 else 0.7
                logger.info("Best match for '$itemName': '${bestMatch.itemName}' (similarity: ${bestMatch.similarity}, distance: ${bestMatch.distance}, threshold: $similarityThreshold)")
                if (bestMatch.similarity >= similarityThreshold) {
                    searchItemName = bestMatch.itemName
                    logger.info("Auto-corrected '$itemName' to '$searchItemName'")
                } else {
                    logger.warn("Best match similarity ${bestMatch.similarity} below threshold $similarityThreshold")
                }
            } else {
                logger.warn("No similar items found for: $itemName")
            }
        } else {
            logger.info("Found exact match for '$itemName': '$searchItemName'")
        }

        searchItemName = searchItemName ?: itemName

        val isRussian = LanguageDetector.isRussian(searchItemName)
        val cacheKey = ItemNameNormalizer.getCacheKey(searchItemName, isRussian)

        val cachedFile = cacheService.get(cacheKey)
        if (cachedFile != null) {
            logger.info("Using cached recipe for: $searchItemName")
            return cachedFile
        }

        logger.info("Searching recipe for: $searchItemName (not in cache)")
        val screenshot = wikiScraper.getRecipeScreenshot(searchItemName)

        if (screenshot != null) {
            cacheService.put(cacheKey, screenshot)
        }

        return screenshot
    }

    fun findSimilarItems(query: String, limit: Int = 5): List<String> {
        return itemSearchService.findBestMatch(query, limit).map { it.itemName }
    }

    fun close() {
        wikiScraper.close()
    }
}
