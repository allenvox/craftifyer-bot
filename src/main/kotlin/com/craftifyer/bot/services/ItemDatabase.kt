package com.craftifyer.bot.services

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.slf4j.LoggerFactory
import java.io.File
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardOpenOption

class ItemDatabase {
    private val logger = LoggerFactory.getLogger(ItemDatabase::class.java)
    private val englishItems = mutableSetOf<String>()
    private val russianItems = mutableSetOf<String>()
    private val wikiLoader = WikiItemLoader()

    private val cacheDir = File(System.getProperty("java.io.tmpdir"), "craftifyer-items-cache").apply {
        if (!exists()) mkdirs()
    }
    private val enCacheFile = File(cacheDir, "items_en.json")
    private val ruCacheFile = File(cacheDir, "items_ru.json")

    init {
        loadItems()
    }

    private fun loadItems() {
        try {
            val enFromCache = loadFromCache(enCacheFile)
            val ruFromCache = loadFromCache(ruCacheFile)

            if (enFromCache.isNotEmpty()) {
                englishItems.addAll(enFromCache)
                logger.info("Loaded ${englishItems.size} English items from cache")
            }

            if (ruFromCache.isNotEmpty()) {
                russianItems.addAll(ruFromCache)
                logger.info("Loaded ${russianItems.size} Russian items from cache")
            }

            if (enFromCache.isEmpty()) {
                logger.info("No English items cache found, loading from wiki...")
                try {
                    val wikiItems = wikiLoader.loadItemsFromWiki(isRussian = false, maxItems = 2000)
                    if (wikiItems.isNotEmpty()) {
                        englishItems.addAll(wikiItems)
                        saveToCache(enCacheFile, wikiItems)
                        logger.info("Loaded ${wikiItems.size} items from English wiki")
                    } else {
                        logger.warn("Failed to load items from English wiki")
                    }
                } catch (e: Exception) {
                    logger.error("Error loading from English wiki: ${e.message}", e)
                }
            }

            if (ruFromCache.isEmpty()) {
                logger.info("No Russian items cache found, loading from wiki...")
                try {
                    val wikiItems = wikiLoader.loadItemsFromWiki(isRussian = true, maxItems = 2000)
                    if (wikiItems.isNotEmpty()) {
                        russianItems.addAll(wikiItems)
                        saveToCache(ruCacheFile, wikiItems)
                        logger.info("Loaded ${wikiItems.size} items from Russian wiki")
                    } else {
                        logger.warn("Failed to load items from Russian wiki")
                    }
                } catch (e: Exception) {
                    logger.error("Error loading from Russian wiki: ${e.message}", e)
                }
            }

        } catch (e: Exception) {
            logger.error("Failed to load items database: ${e.message}", e)
        }
    }

    private fun loadFromCache(cacheFile: File): Set<String> {
        if (!cacheFile.exists()) {
            return emptySet()
        }

        return try {
            val type = object : TypeToken<List<String>>() {}.type
            val items: List<String> = Gson().fromJson(
                InputStreamReader(Files.newInputStream(cacheFile.toPath()), StandardCharsets.UTF_8),
                type
            )
            items.toSet()
        } catch (e: Exception) {
            logger.warn("Failed to load from cache ${cacheFile.name}: ${e.message}")
            emptySet()
        }
    }

    private fun saveToCache(cacheFile: File, items: Set<String>) {
        try {
            val json = Gson().toJson(items.sorted())
            Files.write(
                cacheFile.toPath(),
                json.toByteArray(Charsets.UTF_8),
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
            )
            logger.info("Saved ${items.size} items to cache: ${cacheFile.name}")
        } catch (e: Exception) {
            logger.warn("Failed to save cache ${cacheFile.name}: ${e.message}")
        }
    }

    fun getItems(isRussian: Boolean): Set<String> {
        return if (isRussian) russianItems else englishItems
    }

    fun refreshFromWiki(isRussian: Boolean, maxItems: Int = 2000) {
        logger.info("Refreshing ${if (isRussian) "Russian" else "English"} items from wiki...")
        val wikiItems = wikiLoader.loadItemsFromWiki(isRussian, maxItems)
        
        if (wikiItems.isNotEmpty()) {
            if (isRussian) {
                russianItems.clear()
                russianItems.addAll(wikiItems)
                saveToCache(ruCacheFile, wikiItems)
                logger.info("Refreshed ${russianItems.size} Russian items from wiki")
            } else {
                englishItems.clear()
                englishItems.addAll(wikiItems)
                saveToCache(enCacheFile, wikiItems)
                logger.info("Refreshed ${englishItems.size} English items from wiki")
            }
        }
    }

}
