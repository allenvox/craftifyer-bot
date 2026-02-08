package com.craftifyer.bot.services

import com.craftifyer.bot.utils.ItemNameNormalizer
import com.craftifyer.bot.utils.LanguageDetector
import org.slf4j.LoggerFactory
import java.io.File

class RecipeService(
    private val cacheService: CacheService = CacheService(),
    private val wikiScraper: WikiScraper = WikiScraper()
) {
    private val logger = LoggerFactory.getLogger(RecipeService::class.java)

    fun getRecipeImageFile(itemName: String): File? {
        val isRussian = LanguageDetector.isRussian(itemName)
        val cacheKey = ItemNameNormalizer.getCacheKey(itemName, isRussian)

        val cachedFile = cacheService.get(cacheKey)
        if (cachedFile != null) {
            logger.info("Using cached recipe for: $itemName")
            return cachedFile
        }

        logger.info("Searching recipe for: $itemName (not in cache)")
        val screenshot = wikiScraper.getRecipeScreenshot(itemName)

        if (screenshot != null) {
            cacheService.put(cacheKey, screenshot)
        }

        return screenshot
    }

    fun close() {
        wikiScraper.close()
    }
}
