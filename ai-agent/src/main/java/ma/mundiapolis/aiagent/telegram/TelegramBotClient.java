package ma.mundiapolis.aiagent.telegram;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import ma.mundiapolis.aiagent.credit.TelegramConversation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardRemove;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/** Client Telegram du chatbot (actif seulement si TELEGRAM_BOT_TOKEN est defini). */
@Component
@ConditionalOnExpression("!'${telegram.bot.token:}'.isBlank()")
public class TelegramBotClient implements LongPollingSingleThreadUpdateConsumer {

    private static final Logger log = LoggerFactory.getLogger(TelegramBotClient.class);
    private static final int TELEGRAM_MAX_LENGTH = 4096;

    private final TelegramConversation conversation;
    private final String token;
    private final TelegramClient telegramClient;
    private TelegramBotsLongPollingApplication botsApplication;

    public TelegramBotClient(TelegramConversation conversation, @Value("${telegram.bot.token}") String token) {
        this.conversation = conversation;
        this.token = token;
        this.telegramClient = new OkHttpTelegramClient(token);
    }

    @PostConstruct
    void start() throws Exception {
        botsApplication = new TelegramBotsLongPollingApplication();
        botsApplication.registerBot(token, this);
        log.info("Bot Telegram demarre");
    }

    @PreDestroy
    void stop() throws Exception {
        if (botsApplication != null) botsApplication.close();
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) return;
        String chatId = update.getMessage().getChatId().toString();
        try {
            // Un groupe contient plusieurs personnes : l'identité bancaire n'est liée qu'à une conversation privée
            if (!update.getMessage().getChat().isUserChat()) {
                send(chatId, TelegramConversation.Reply.of("Écrivez-moi en conversation privée."));
                return;
            }
            telegramClient.execute(new SendChatAction(chatId, ActionType.TYPING.toString()));
            send(chatId, conversation.handle(chatId, update.getMessage().getText()));
        } catch (Exception e) {
            log.error("Erreur Telegram", e);
            try {
                send(chatId, TelegramConversation.Reply.of("Désolé, une erreur est survenue."));
            } catch (Exception ignored) { }
        }
    }

    private void send(String chatId, TelegramConversation.Reply reply) throws Exception {
        String text = reply.text();
        for (int i = 0; i < text.length(); i += TELEGRAM_MAX_LENGTH) {
            String part = text.substring(i, Math.min(text.length(), i + TELEGRAM_MAX_LENGTH));
            telegramClient.execute(SendMessage.builder().chatId(chatId).text(part)
                    .replyMarkup(keyboard(reply)).build());
        }
    }

    private static ReplyKeyboard keyboard(TelegramConversation.Reply reply) {
        if (reply.buttons().isEmpty()) return new ReplyKeyboardRemove(true);
        return ReplyKeyboardMarkup.builder().resizeKeyboard(true).oneTimeKeyboard(true)
                .keyboardRow(new KeyboardRow(reply.buttons().toArray(String[]::new))).build();
    }
}
