package com.craftifyer.bot.config

object Messages {
    val START_MESSAGE = """
        👋 Привет! Я бот для поиска рецептов крафта Minecraft!
        
        Используй команды:
        /craft <название предмета> - получить рецепт крафта
        /help - показать справку
        
        Пример: /craft iron trapdoor
    """.trimIndent()

    val HELP_MESSAGE = """
        📖 Справка по использованию бота:
        
        /craft <название предмета> - получить изображение рецепта крафта
        
        Примеры:
        /craft iron trapdoor
        /craft diamond sword
        /craft crafting table
        
        Название предмета можно вводить на английском или русском языке.
    """.trimIndent()

    const val EMPTY_ITEM_NAME = "❌ Пожалуйста, укажите название предмета.\nПример: /craft iron trapdoor"

    fun recipeNotFound(itemName: String) = """
        ❌ Рецепт для '$itemName' не найден.
        
        Возможные причины:
        • Предмет не существует в Minecraft
        • Предмет не имеет рецепта крафта
        • Неправильное название предмета
        
        Попробуйте использовать английское название или проверьте правильность написания.
    """.trimIndent()

    fun recipeNotFoundWithSuggestions(itemName: String, suggestions: List<String>): String {
        val suggestionsText = suggestions.take(5).joinToString("\n") { "• $it" }
        return """
            ❌ Рецепт для '$itemName' не найден.
            
            Возможно, вы имели в виду:
            $suggestionsText
            
            Попробуйте использовать одно из предложенных названий.
        """.trimIndent()
    }

    fun recipeCaption(itemName: String) = "🔨 Рецепт крафта: $itemName"

    const val ERROR_SENDING_PHOTO = "❌ Ошибка при отправке изображения"
    const val ERROR_SEARCHING_RECIPE = "❌ Произошла ошибка при поиске рецепта. Попробуйте позже."
}
