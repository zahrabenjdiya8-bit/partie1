package ma.mundiapolis.ebankservice.mcp;

import ma.mundiapolis.ebankservice.service.BankAccountService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** L'identifiant client est injecté par le chatbot à partir de l'association Telegram vérifiée, jamais par le LLM. */
@Component
public class AccountMcpTools {

    private final BankAccountService accounts;

    public AccountMcpTools(BankAccountService accounts) {
        this.accounts = accounts;
    }

    public record AccountSummary(String id, String type, BigDecimal soldeMad) {}

    @Tool(name = "consulterComptes", description = "Liste les comptes bancaires et les soldes d'un client")
    public List<AccountSummary> accounts(@ToolParam(description = "Identifiant du client") Long customerId) {
        return accounts.findByCustomerId(customerId).stream()
                .map(a -> new AccountSummary(a.getId(), a.getType(), a.getBalance())).toList();
    }
}
