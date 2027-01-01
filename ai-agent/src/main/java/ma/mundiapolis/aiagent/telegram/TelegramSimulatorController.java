package ma.mundiapolis.aiagent.telegram;

import ma.mundiapolis.aiagent.credit.TelegramConversation;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rejoue la conversation Telegram sans jeton BotFather, pour les tests locaux. L'appelant choisit le chatId :
 * à n'activer (TELEGRAM_SIMULATOR=true) que sur un poste de démonstration.
 */
@RestController
@RequestMapping("/telegram-simulator")
@ConditionalOnProperty(name = "ebank.telegram.simulator", havingValue = "true")
public class TelegramSimulatorController {

    private final TelegramConversation conversation;

    public TelegramSimulatorController(TelegramConversation conversation) {
        this.conversation = conversation;
    }

    public record Message(String chatId, String text) {}

    @PostMapping
    public TelegramConversation.Reply send(@RequestBody Message message) {
        return conversation.handle("sim-" + message.chatId(), message.text());
    }
}
