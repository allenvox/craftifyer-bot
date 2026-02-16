package com.craftifyer.bot.handlers

import com.craftifyer.bot.config.Messages
import com.craftifyer.bot.services.RecipeService
import com.github.kotlintelegrambot.entities.ChatId
import org.slf4j.LoggerFactory
import java.io.File

class CommandHandler(
    private val recipeService: RecipeService
) {
    private val logger = LoggerFactory.getLogger(CommandHandler::class.java)

    fun handleCraftCommand(
        bot: com.github.kotlintelegrambot.Bot,
        chatId: Long,
        itemName: String
    ) {
        if (itemName.isEmpty()) {
            bot.sendMessage(
                chatId = ChatId.fromId(chatId),
                text = Messages.EMPTY_ITEM_NAME
            )
            return
        }

        try {
            logger.info("Processing craft command for: $itemName")
            val recipeFile = recipeService.getRecipeImageFile(itemName)
            sendRecipeResult(bot, chatId, itemName, recipeFile)
        } catch (e: Exception) {
            logger.error("Error processing craft command", e)
            bot.sendMessage(
                chatId = ChatId.fromId(chatId),
                text = Messages.ERROR_SEARCHING_RECIPE
            )
        }
    }

    fun handleTextMessage(
        bot: com.github.kotlintelegrambot.Bot,
        chatId: Long,
        text: String
    ) {
        if (text.length <= 2) {
            return
        }

        try {
            logger.info("Processing text message as item name: $text")
            val recipeFile = recipeService.getRecipeImageFile(text)
            sendRecipeResult(bot, chatId, text, recipeFile)
        } catch (e: Exception) {
            logger.error("Error processing text message", e)
        }
    }

    private fun sendRecipeResult(
        bot: com.github.kotlintelegrambot.Bot,
        chatId: Long,
        itemName: String,
        recipeFile: File?
    ) {
        if (recipeFile != null && recipeFile.exists()) {
            sendPhoto(bot, chatId, itemName, recipeFile)
        } else {
            val suggestions = recipeService.findSimilarItems(itemName, limit = 5)
            val message = if (suggestions.isNotEmpty()) {
                Messages.recipeNotFoundWithSuggestions(itemName, suggestions)
            } else {
                Messages.recipeNotFound(itemName)
            }
            bot.sendMessage(
                chatId = ChatId.fromId(chatId),
                text = message
            )
        }
    }

    private fun sendPhoto(
        bot: com.github.kotlintelegrambot.Bot,
        chatId: Long,
        itemName: String,
        photoFile: File
    ) {
        try {
            logger.info("Sending photo: ${photoFile.absolutePath}")
            val result = bot.sendPhoto(
                chatId = ChatId.fromId(chatId),
                photo = photoFile,
                caption = Messages.recipeCaption(itemName)
            )

            if (!isCachedFile(photoFile)) {
                photoFile.delete()
            }

            val error = result.second
            if (error != null) {
                logger.error("Error sending photo: ${error.message}", error)
                bot.sendMessage(
                    chatId = ChatId.fromId(chatId),
                    text = "${Messages.ERROR_SENDING_PHOTO}: ${error.message}"
                )
            } else {
                logger.info("Photo sent successfully")
            }
        } catch (e: Exception) {
            logger.error("Exception while sending photo", e)

            if (!isCachedFile(photoFile)) {
                photoFile.delete()
            }

            bot.sendMessage(
                chatId = ChatId.fromId(chatId),
                text = "${Messages.ERROR_SENDING_PHOTO}: ${e.message}"
            )
        }
    }

    private fun isCachedFile(file: File): Boolean {
        return file.parentFile?.name?.contains("craftifyer-cache") == true
    }
}
