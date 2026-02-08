package com.craftifyer.bot

import com.craftifyer.bot.config.BotConfig
import com.craftifyer.bot.config.Messages
import com.craftifyer.bot.handlers.CommandHandler
import com.craftifyer.bot.services.RecipeService
import com.github.kotlintelegrambot.bot
import com.github.kotlintelegrambot.dispatch
import com.github.kotlintelegrambot.dispatcher.command
import com.github.kotlintelegrambot.dispatcher.message
import com.github.kotlintelegrambot.entities.ChatId
import org.slf4j.LoggerFactory

fun main() {
    val logger = LoggerFactory.getLogger("CraftifyerBot")
    val recipeService = RecipeService()
    val commandHandler = CommandHandler(recipeService)
    Runtime.getRuntime().addShutdownHook(Thread {
        logger.info("Shutting down bot...")
        recipeService.close()
        logger.info("Bot stopped")
    })
    val bot = bot {
        token = BotConfig.botToken
        dispatch {
            command("start") {
                bot.sendMessage(
                    chatId = ChatId.fromId(message.chat.id),
                    text = Messages.START_MESSAGE
                )
            }

            command("help") {
                bot.sendMessage(
                    chatId = ChatId.fromId(message.chat.id),
                    text = Messages.HELP_MESSAGE
                )
            }

            command("craft") {
                val itemName = args.joinToString(" ").trim()
                commandHandler.handleCraftCommand(
                    bot = bot,
                    chatId = message.chat.id,
                    itemName = itemName
                )
            }

            message {
                val text = message.text ?: return@message
                if (text.startsWith("/")) {
                    return@message
                }
                commandHandler.handleTextMessage(
                    bot = bot,
                    chatId = message.chat.id,
                    text = text
                )
            }
        }
    }

    logger.info("Bot started...")
    bot.startPolling()
}
