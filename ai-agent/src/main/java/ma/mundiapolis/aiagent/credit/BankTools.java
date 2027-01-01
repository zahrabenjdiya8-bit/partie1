package ma.mundiapolis.aiagent.credit;

import ma.mundiapolis.aiagent.mcp.McpToolGateway;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Appels MCP typés. L'identifiant de conversation vient de Telegram, jamais du texte du message ni du LLM. */
@Component
public class BankTools {

    private final McpToolGateway mcp;

    public BankTools(McpToolGateway mcp) {
        this.mcp = mcp;
    }

    public record Client(boolean ok, String message, Long customerId, String customerName) {}

    public record Deposit(boolean ok, String message, String reference, String status) {}

    public record Request(String reference, BigDecimal montant, int dureeMois, String statut, Instant deposeeLe, String motif) {}

    public record Requests(boolean ok, String message, List<Request> demandes) {}

    public record Account(String id, String type, BigDecimal soldeMad) {}

    public Client link(String chatId, String code) {
        return mcp.call("credit", "lierCompteTelegram", Map.of("chatId", chatId, "code", code), Client.class);
    }

    public Client identify(String chatId) {
        return mcp.call("credit", "identifierClientTelegram", Map.of("chatId", chatId), Client.class);
    }

    public Deposit deposit(String chatId, BigDecimal amount, int months, String confirmationKey) {
        return mcp.call("credit", "deposerDemandeCredit", Map.of("chatId", chatId, "montant", amount,
                "dureeMois", months, "cleConfirmation", confirmationKey), Deposit.class);
    }

    public Requests requests(String chatId) {
        return mcp.call("credit", "consulterDemandesCredit", Map.of("chatId", chatId), Requests.class);
    }

    public List<Account> accounts(Long customerId) {
        return List.of(mcp.call("ebank", "consulterComptes", Map.of("customerId", customerId), Account[].class));
    }
}
