package com.craftifyer.bot.utils

object LanguageDetector {
    fun isRussian(text: String): Boolean {
        return text.any { it.code in 0x0400..0x04FF } // Cyrillic character range
    }

    fun getLanguageCode(text: String): String {
        return if (isRussian(text)) "ru" else "en"
    }
}
