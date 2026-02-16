package com.craftifyer.bot.services

import com.craftifyer.bot.config.BotConfig
import com.craftifyer.bot.utils.ItemNameNormalizer
import com.craftifyer.bot.utils.LanguageDetector
import io.github.bonigarcia.wdm.WebDriverManager
import org.openqa.selenium.By
import org.openqa.selenium.OutputType
import org.openqa.selenium.TakesScreenshot
import org.openqa.selenium.WebDriver
import org.openqa.selenium.WebElement
import org.openqa.selenium.chrome.ChromeDriver
import org.openqa.selenium.chrome.ChromeOptions
import org.slf4j.LoggerFactory
import java.io.File
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class WikiScraper {
    private val logger = LoggerFactory.getLogger(WikiScraper::class.java)
    private var driver: WebDriver? = null

    init {
        try {
            WebDriverManager.chromedriver().setup()
            logger.info("ChromeDriver setup completed")
        } catch (e: Exception) {
            logger.error("Failed to setup ChromeDriver: ${e.message}", e)
        }
    }

    fun getRecipeScreenshot(itemName: String): File? {
        val isRussianQuery = LanguageDetector.isRussian(itemName)
        val pageNameVariants = ItemNameNormalizer.generateVariants(itemName)

        var webDriver: WebDriver? = null
        return try {
            logger.info("Searching recipe for: $itemName (language: ${if (isRussianQuery) "ru" else "en"})")

            webDriver = createWebDriver()
            this.driver = webDriver

            var pageExistsButNoRecipe = false

            for (pageName in pageNameVariants) {
                val pageUrl = buildWikiUrl(pageName, isRussianQuery)
                logger.debug("Trying URL: $pageUrl")

                try {
                    webDriver.get(pageUrl)
                    Thread.sleep(BotConfig.PAGE_LOAD_TIMEOUT_MS)

                    val pageTitle = webDriver.title
                    if (pageTitle.contains("404") || pageTitle.contains("Not Found") || pageTitle.isEmpty()) {
                        logger.debug("Page not found: $pageUrl")
                        continue
                    }

                    val recipeElement = findRecipeElement(webDriver, isRussianQuery)

                    if (recipeElement == null) {
                        if (checkIfPageHasNoRecipe(webDriver)) {
                            logger.warn("Page exists but no recipe found for: $itemName")
                            pageExistsButNoRecipe = true
                            break
                        }
                        continue
                    }

                    val screenshot = recipeElement.getScreenshotAs(OutputType.FILE)
                    logger.info("Screenshot taken: ${screenshot.absolutePath}")
                    return screenshot

                } catch (e: Exception) {
                    logger.warn("Failed to process page $pageUrl: ${e.message}")
                    continue
                }
            }

            if (pageExistsButNoRecipe) {
                logger.warn("Recipe not found for: $itemName (page exists but has no recipe)")
            } else {
                logger.warn("Recipe not found for: $itemName (page not found)")
            }
            null

        } catch (e: Exception) {
            logger.error("Error getting recipe screenshot for $itemName", e)
            null
        } finally {
            // WebDriver is kept open for reuse
        }
    }

    private fun createWebDriver(): WebDriver {
        val options = ChromeOptions()
        options.addArguments("--headless")
        options.addArguments("--no-sandbox")
        options.addArguments("--disable-dev-shm-usage")
        options.addArguments("--disable-gpu")
        options.addArguments("--window-size=${BotConfig.BROWSER_WINDOW_SIZE}")
        options.addArguments("--user-agent=${BotConfig.USER_AGENT}")
        return ChromeDriver(options)
    }

    private fun buildWikiUrl(pageName: String, isRussian: Boolean): String {
        val pageNameForUrl = pageName.replace(" ", "_")
        val encodedPageName = URLEncoder.encode(pageNameForUrl, StandardCharsets.UTF_8)
        val baseUrl = if (isRussian) BotConfig.WIKI_BASE_URL_RU else BotConfig.WIKI_BASE_URL_EN
        return "$baseUrl/w/$encodedPageName"
    }

    private fun findRecipeElement(webDriver: WebDriver, isRussian: Boolean): WebElement? {
        val recipeSelectors = if (isRussian) {
            listOf(
                "//table[@data-description='Рецепты крафта']",
                "//table[contains(@class, 'wikitable') and contains(@data-description, 'Рецепты крафта')]",
                "//table[contains(@class, 'wikitable') and contains(@data-description, 'крафт')]",
                "//table[contains(@class, 'wikitable') and contains(@class, 'recipe-table')]",
                "//table[contains(@class, 'wikitable') and contains(@class, 'collapsible')]",
                "//table[contains(@class, 'wikitable')]",
                "//div[contains(@class, 'mw-parser-output')]//table[contains(@class, 'wikitable')]"
            )
        } else {
            listOf(
                "//table[@data-description='Crafting recipes']",
                "//table[contains(@class, 'wikitable') and contains(@data-description, 'Crafting')]",
                "//table[contains(@class, 'wikitable') and contains(@class, 'collapsible')]",
                "//table[contains(@class, 'wikitable')]",
                "//div[contains(@class, 'mw-parser-output')]//table[contains(@class, 'wikitable')]"
            )
        }

        for (selector in recipeSelectors) {
            try {
                val elements = webDriver.findElements(By.xpath(selector))
                if (elements.isNotEmpty()) {
                    logger.debug("Found recipe table with selector: $selector")
                    return elements.first()
                }
            } catch (e: Exception) {
                logger.debug("Selector $selector failed: ${e.message}")
            }
        }

        return null
    }

    private fun checkIfPageHasNoRecipe(webDriver: WebDriver): Boolean {
        val allTables = webDriver.findElements(By.xpath("//table[contains(@class, 'wikitable')]"))

        val hasRecipe = allTables.any { table ->
            try {
                val dataDesc = table.getAttribute("data-description") ?: ""
                val classes = table.getAttribute("class") ?: ""
                dataDesc.contains("крафт", ignoreCase = true) ||
                dataDesc.contains("Crafting", ignoreCase = true) ||
                classes.contains("recipe-table", ignoreCase = true)
            } catch (e: Exception) {
                false
            }
        }

        if (!hasRecipe) {
            val pageText = try {
                webDriver.findElement(By.tagName("body")).text.lowercase()
            } catch (e: Exception) {
                ""
            }

            val isPageNotFound = pageText.contains("не найдена") ||
                pageText.contains("not found") ||
                pageText.contains("does not exist") ||
                pageText.contains("страница не существует") ||
                pageText.contains("page does not exist")

            return !isPageNotFound
        }

        return false
    }

    fun close() {
        driver?.quit()
        driver = null
    }
}
