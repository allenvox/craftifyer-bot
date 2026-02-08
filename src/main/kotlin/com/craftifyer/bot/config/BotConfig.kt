package com.craftifyer.bot.config

import java.io.File

object BotConfig {
    val botToken: String = System.getenv("TELEGRAM_BOT_TOKEN")
        ?: throw IllegalStateException("TELEGRAM_BOT_TOKEN environment variable is not set")

    const val WIKI_BASE_URL_EN = "https://minecraft.wiki"
    const val WIKI_BASE_URL_RU = "https://ru.minecraft.wiki"

    const val PAGE_LOAD_TIMEOUT_MS = 3000L
    const val CACHE_TTL_DAYS = 7

    val tempDir: File = File(System.getProperty("java.io.tmpdir"), "craftifyer-bot").apply {
        if (!exists()) mkdirs()
    }
    val cacheDir: File = File(System.getProperty("java.io.tmpdir"), "craftifyer-cache").apply {
        if (!exists()) mkdirs()
    }

    const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
    const val BROWSER_WINDOW_SIZE = "1920,1080"
}
