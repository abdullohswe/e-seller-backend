package uz.sellerbot.bot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.AfterBotRegistration;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.DefaultLongPollingUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.menubutton.SetChatMenuButton;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.menubutton.MenuButtonWebApp;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.api.objects.webapp.WebAppInfo;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import uz.sellerbot.config.AppProperties;

/**
 * Telegram bot (long polling). Only starts when app.telegram.bot-token is set,
 * so the backend can run without a bot in local dev and tests.
 */
@Component
@ConditionalOnExpression("!'${app.telegram.bot-token:}'.isBlank() and ${app.telegram.bot-enabled:true}")
public class SellerBot implements SpringLongPollingBot {

    private static final Logger log = LoggerFactory.getLogger(SellerBot.class);

    private final AppProperties props;
    private final TelegramClient client;
    private final LongPollingUpdateConsumer updates = new DefaultLongPollingUpdateConsumer() {
        @Override
        public void consume(Update update) {
            handle(update);
        }
    };

    public SellerBot(AppProperties props) {
        this.props = props;
        this.client = new OkHttpTelegramClient(props.telegram().botToken());
    }

    @Override
    public String getBotToken() {
        return props.telegram().botToken();
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return updates;
    }

    /** Adds the "Open app" button next to the chat input for all users. */
    @AfterBotRegistration
    public void setMenuButton() {
        try {
            client.execute(SetChatMenuButton.builder()
                    .menuButton(MenuButtonWebApp.builder()
                            .text("Uzum Seller")
                            .webAppInfo(new WebAppInfo(props.webappUrl()))
                            .build())
                    .build());
            log.info("Bot registered, menu button points to {}", props.webappUrl());
        } catch (TelegramApiException e) {
            log.warn("Could not set menu button: {}", e.getMessage());
        }
    }

    void handle(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) return;
        Message msg = update.getMessage();
        String text = msg.getText().trim();
        String lang = msg.getFrom() != null ? msg.getFrom().getLanguageCode() : null;

        if (text.startsWith("/start")) {
            sendWelcome(msg.getChatId(), lang, msg.getFrom() != null ? msg.getFrom().getFirstName() : null);
        } else if (text.startsWith("/help")) {
            send(SendMessage.builder().chatId(msg.getChatId()).text(BotTexts.help(lang)).build());
        }
    }

    private void sendWelcome(long chatId, String lang, String firstName) {
        InlineKeyboardButton open = InlineKeyboardButton.builder()
                .text(BotTexts.openApp(lang))
                .webApp(new WebAppInfo(props.webappUrl()))
                .build();
        send(SendMessage.builder()
                .chatId(chatId)
                .text(BotTexts.welcome(lang, firstName))
                .replyMarkup(new InlineKeyboardMarkup(java.util.List.of(new InlineKeyboardRow(open))))
                .build());
    }

    private void send(SendMessage message) {
        try {
            client.execute(message);
        } catch (TelegramApiException e) {
            log.warn("Failed to send message to {}: {}", message.getChatId(), e.getMessage());
        }
    }
}
