# Telegram bot / Телеграм-бот
# 1) Terminal: pip install pyTelegramBotAPI
# 2) Get a token from @BotFather and paste it into token.txt
import pathlib
import sys

try:
    import telebot
except ImportError:
    sys.exit("Run in the terminal: pip install pyTelegramBotAPI")

token = pathlib.Path(__file__).with_name("token.txt").read_text().strip()
if ":" not in token:
    sys.exit("Put your @BotFather token into token.txt / Вставьте токен в token.txt")

bot = telebot.TeleBot(token)


@bot.message_handler(commands=["start"])
def start(message):
    bot.reply_to(message, "PyForge: бот работает! / The bot is running!")


@bot.message_handler(func=lambda m: True)
def echo(message):
    bot.reply_to(message, message.text)


print("Bot started")
bot.infinity_polling()
