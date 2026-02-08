package com.craftifyer.bot.services

import com.craftifyer.bot.config.BotConfig
import org.slf4j.LoggerFactory
import java.io.File

class CacheService {
    private val logger = LoggerFactory.getLogger(CacheService::class.java)
    private val cache = mutableMapOf<String, File>()
    init {
        cleanupOldCacheFiles()
        loadCacheFromDisk()
    }

    fun get(cacheKey: String): File? {
        val cachedFile = cache[cacheKey]
        if (cachedFile != null && cachedFile.exists()) {
            logger.debug("Cache hit (memory) for key: $cacheKey")
            return cachedFile
        }

        val diskCacheFile = findCacheFileOnDisk(cacheKey)
        if (diskCacheFile != null && diskCacheFile.exists()) {
            logger.debug("Cache hit (disk) for key: $cacheKey")
            cache[cacheKey] = diskCacheFile
            return diskCacheFile
        }
        
        logger.debug("Cache miss for key: $cacheKey")
        return null
    }

    fun put(cacheKey: String, file: File) {
        val cachedFile = File(BotConfig.cacheDir, "${cacheKey}_${System.currentTimeMillis()}.png")
        file.copyTo(cachedFile, overwrite = true)
        cache[cacheKey] = cachedFile
        logger.info("Cached recipe: $cacheKey -> ${cachedFile.absolutePath}")
    }

    private fun cleanupOldCacheFiles() {
        try {
            val cutoffTime = System.currentTimeMillis() - (BotConfig.CACHE_TTL_DAYS * 24 * 60 * 60 * 1000)
            var deletedCount = 0
            BotConfig.cacheDir.listFiles()?.forEach { file ->
                if (file.isFile && file.extension == "png" && file.lastModified() < cutoffTime) {
                    if (file.delete()) {
                        deletedCount++
                    }
                }
            }
            if (deletedCount > 0) {
                logger.info("Cleaned up $deletedCount old cache files")
            }
        } catch (e: Exception) {
            logger.warn("Failed to cleanup cache: ${e.message}")
        }
    }

    private fun loadCacheFromDisk() {
        try {
            var loadedCount = 0
            BotConfig.cacheDir.listFiles()?.forEach { file ->
                if (file.isFile && file.extension == "png") {
                    val fileName = file.nameWithoutExtension
                    val underscoreIndex = fileName.lastIndexOf('_')
                    if (underscoreIndex > 0) {
                        val key = fileName.substring(0, underscoreIndex)
                        val existing = cache[key]
                        if (existing == null || !existing.exists() || file.lastModified() > existing.lastModified()) {
                            cache[key] = file
                            loadedCount++
                        }
                    }
                }
            }
            if (loadedCount > 0) {
                logger.info("Loaded $loadedCount cached recipes from disk")
            }
        } catch (e: Exception) {
            logger.warn("Failed to load cache from disk: ${e.message}")
        }
    }

    private fun findCacheFileOnDisk(cacheKey: String): File? {
        try {
            var latestFile: File? = null
            var latestTime = 0L
            BotConfig.cacheDir.listFiles()?.forEach { file ->
                if (file.isFile && file.extension == "png") {
                    val fileName = file.nameWithoutExtension
                    val underscoreIndex = fileName.lastIndexOf('_')
                    if (underscoreIndex > 0) {
                        val key = fileName.substring(0, underscoreIndex)
                        if (key == cacheKey && file.lastModified() > latestTime) {
                            latestFile = file
                            latestTime = file.lastModified()
                        }
                    }
                }
            }
            return latestFile
        } catch (e: Exception) {
            logger.debug("Failed to find cache file on disk: ${e.message}")
            return null
        }
    }
}
