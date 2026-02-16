package com.craftifyer.bot.services

import com.craftifyer.bot.config.BotConfig
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.Request
import org.slf4j.LoggerFactory
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class WikiItemLoader {
    private val logger = LoggerFactory.getLogger(WikiItemLoader::class.java)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun loadItemsFromWiki(isRussian: Boolean, maxItems: Int = 1000): Set<String> {
        val items = mutableSetOf<String>()
        val baseUrl = if (isRussian) BotConfig.WIKI_BASE_URL_RU else BotConfig.WIKI_BASE_URL_EN
        val categoryName = if (isRussian) "Категория:Предметы" else "Category:Items"

        try {
            logger.info("Loading items from wiki: $baseUrl (category: $categoryName)")

            var continueToken: String? = null
            var loadedCount = 0

            do {
                val url = buildApiUrl(baseUrl, categoryName, continueToken)
                logger.debug("Fetching from: $url")

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", BotConfig.USER_AGENT)
                    .build()

                val response = httpClient.newCall(request).execute()
                if (!response.isSuccessful) {
                    logger.warn("Failed to fetch items: HTTP ${response.code}")
                    break
                }

                val responseBody = response.body?.string() ?: break
                val json = JsonParser.parseString(responseBody).asJsonObject

                val query = json.getAsJsonObject("query") ?: break
                val categoryMembers = query.getAsJsonArray("categorymembers") ?: break

                for (page in categoryMembers) {
                    val pageObj = page.asJsonObject
                    val title = pageObj.get("title").asString

                    if (title.startsWith("Category:") || 
                        title.startsWith("Категория:") ||
                        title.startsWith("Template:") ||
                        title.startsWith("Шаблон:") ||
                        title.contains("(disambiguation)") ||
                        title.contains("(значения)")) {
                        continue
                    }

                    val normalizedTitle = title
                        .replace("Category:", "")
                        .replace("Категория:", "")
                        .trim()

                    if (normalizedTitle.isNotEmpty()) {
                        items.add(normalizedTitle)
                        loadedCount++
                    }

                    if (loadedCount >= maxItems) {
                        logger.info("Reached max items limit: $maxItems")
                        return items
                    }
                }

                val continueObj = json.getAsJsonObject("continue")
                continueToken = continueObj?.get("cmcontinue")?.asString

                logger.debug("Loaded $loadedCount items so far...")

                Thread.sleep(500)

            } while (continueToken != null && loadedCount < maxItems)

            logger.info("Successfully loaded ${items.size} items from wiki")

        } catch (e: Exception) {
            logger.error("Error loading items from wiki: ${e.message}", e)
        }

        return items
    }

    private fun buildApiUrl(baseUrl: String, categoryName: String, continueToken: String?): String {
        val encodedCategory = URLEncoder.encode(categoryName, StandardCharsets.UTF_8.toString())
        var url = "$baseUrl/api.php?action=query&format=json&list=categorymembers" +
                "&cmtitle=$encodedCategory&cmnamespace=0&cmlimit=500"

        if (continueToken != null) {
            url += "&cmcontinue=${URLEncoder.encode(continueToken, StandardCharsets.UTF_8.toString())}"
        }

        return url
    }
}
