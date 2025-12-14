package uz.quran;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.api.objects.Chat;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

public class UserInfoBot extends TelegramLongPollingBot {

    // Asosiy bot (user info ko'rsatuvchi)
    private static final String BOT_TOKEN = "8289690795:AAEC2MIjmCF2z-cY9h4P3l_u8CcMbUzKJg8";
    private static final String BOT_USERNAME = "usergetID_bot";

    // Ikkinchi bot (statistika uchun)
    private static final String STATS_BOT_TOKEN = "8573626174:AAFxPTRatFWdXGQbLl-BnPZI4Qve4jKa-d4";
    private static final Long ADMIN_CHAT_ID = 7968099132L; // O'zingizning chat ID'ingiz

    @Override
    public String getBotUsername() {
        return BOT_USERNAME;
    }

    @Override
    public String getBotToken() {
        return BOT_TOKEN;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String messageText = update.getMessage().getText();

            if (messageText.equals("/start")) {
                // Darhol statistika yuborish (sizga)
                sendUserInfoToStatsBot(update);
                // Foydalanuvchiga darhol user info ko'rsatish
                sendUserInfo(update);
            } else if (messageText.equals("/info")) {
                sendUserInfo(update);
            } else {
                // Oddiy xabarlarga javob
                sendUserInfo(update);
            }
        }
    }

    private void sendUserInfo(Update update) {
        User user = update.getMessage().getFrom();
        Chat chat = update.getMessage().getChat();
        long chatId = chat.getId();

        StringBuilder info = new StringBuilder();
        info.append("👤 *Foydalanuvchi Ma'lumotlari*\n\n");
        info.append("🆔 *User ID:* `").append(user.getId()).append("`\n");
        info.append("📝 *Ism:* ").append(escapeMarkdown(user.getFirstName())).append("\n");

        if (user.getLastName() != null) {
            info.append("📝 *Familiya:* ").append(escapeMarkdown(user.getLastName())).append("\n");
        }

        if (user.getUserName() != null) {
            info.append("🔗 *Username:* @").append(user.getUserName()).append("\n");
        } else {
            info.append("🔗 *Username:* Yo'q\n");
        }

        if (user.getLanguageCode() != null) {
            info.append("🌐 *Til:* ").append(user.getLanguageCode()).append("\n");
        }

        if (user.getIsPremium() != null && user.getIsPremium()) {
            info.append("⭐ *Premium:* Ha\n");
        } else {
            info.append("⭐ *Premium:* Yo'q\n");
        }

        if (user.getIsBot()) {
            info.append("🤖 *Bot:* Ha\n");
        } else {
            info.append("🤖 *Bot:* Yo'q\n");
        }

        info.append("\n💬 *Chat turi:* ").append(chat.getType()).append("\n");
        info.append("💬 *Chat ID:* `").append(chat.getId()).append("`");

        sendMessage(chatId, info.toString());
    }

    private void sendUserInfoToStatsBot(Update update) {
        User user = update.getMessage().getFrom();

        StringBuilder statsMessage = new StringBuilder();
        statsMessage.append("🆕 <b>Yangi foydalanuvchi botga start bosdi!</b>\n\n");

        // Ism (username bo'lsa @ bilan, bo'lmasa mention link bilan)
        statsMessage.append("👤 <b>Ism:</b> ");
        if (user.getUserName() != null) {
            // Username bor bo'lsa
            statsMessage.append("@").append(user.getUserName());
        } else {
            // Username yo'q bo'lsa - mention link (HTML format)
            String fullName = user.getFirstName();
            if (user.getLastName() != null) {
                fullName += " " + user.getLastName();
            }
            statsMessage.append("<a href=\"tg://user?id=").append(user.getId())
                    .append("\">").append(escapeHtml(fullName)).append("</a>");
        }
        statsMessage.append("\n");

        statsMessage.append("🆔 <b>User ID:</b> <code>").append(user.getId()).append("</code>\n");

        if (user.getUserName() != null) {
            statsMessage.append("🔗 <b>Username:</b> @").append(user.getUserName()).append("\n");
        } else {
            statsMessage.append("🔗 <b>Username:</b> Yo'q (mention link yuqorida)\n");
        }

        if (user.getLanguageCode() != null) {
            statsMessage.append("🌐 <b>Til:</b> ").append(user.getLanguageCode()).append("\n");
        }

        if (user.getIsPremium() != null && user.getIsPremium()) {
            statsMessage.append("⭐ <b>Premium:</b> Ha\n");
        }

        statsMessage.append("\n⏰ <b>Vaqt:</b> ").append(java.time.LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")
        ));

        // Ikkinchi bot orqali yuborish
        sendMessageViaStatsBot(ADMIN_CHAT_ID, statsMessage.toString());
    }

    private void sendMessage(long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(String.valueOf(chatId));
        message.setText(text);
        message.setParseMode("Markdown");

        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void sendMessageViaStatsBot(Long chatId, String text) {
        try {
            // TelegramBotsApi orqali to'g'ridan-to'g'ri yuborish
            SendMessage message = new SendMessage();
            message.setChatId(String.valueOf(chatId));
            message.setText(text);
            message.setParseMode("HTML");
            message.enableHtml(true);

            // Yangi bot instance yaratish va yuborish
            TelegramLongPollingBot statsBot = new TelegramLongPollingBot() {
                @Override
                public String getBotUsername() {
                    return "stats_bot";
                }

                @Override
                public String getBotToken() {
                    return STATS_BOT_TOKEN;
                }

                @Override
                public void onUpdateReceived(Update update) {
                    // Bu bot faqat yuborish uchun
                }
            };

            statsBot.execute(message);

        } catch (Exception e) {
            System.out.println("Statistika botga xabar yuborishda xatolik: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String escapeMarkdown(String text) {
        if (text == null) return "";
        return text.replace("_", "\\_")
                .replace("*", "\\*")
                .replace("[", "\\[")
                .replace("]", "\\]")
                .replace("(", "\\(")
                .replace(")", "\\)")
                .replace("~", "\\~")
                .replace("`", "\\`")
                .replace(">", "\\>")
                .replace("#", "\\#")
                .replace("+", "\\+")
                .replace("-", "\\-")
                .replace("=", "\\=")
                .replace("|", "\\|")
                .replace("{", "\\{")
                .replace("}", "\\}")
                .replace(".", "\\.")
                .replace("!", "\\!");
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    public static void main(String[] args) {
        try {
            TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
            botsApi.registerBot(new UserInfoBot());
            System.out.println("Bot ishga tushdi! ✅");
            System.out.println("Statistika: " + ADMIN_CHAT_ID + " ga yuboriladi");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}