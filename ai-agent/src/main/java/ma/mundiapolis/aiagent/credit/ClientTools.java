package ma.mundiapolis.aiagent.credit;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Outils proposés au LLM pour un client Telegram précis. L'identité est fixée par le constructeur, et aucun
 * outil ne permet d'enregistrer une demande : le LLM peut seulement préparer un récapitulatif à confirmer.
 */
public class ClientTools {

    private final BankTools bank;
    private final String chatId;
    private final Long customerId;
    private final BiConsumer<BigDecimal, Integer> prepareDraft;

    ClientTools(BankTools bank, String chatId, Long customerId, BiConsumer<BigDecimal, Integer> prepareDraft) {
        this.bank = bank;
        this.chatId = chatId;
        this.customerId = customerId;
        this.prepareDraft = prepareDraft;
    }

    @Tool(name = "mesDemandesCredit", description = "Demandes de crédit du client et leur statut")
    public List<BankTools.Request> requests() { return bank.requests(chatId).demandes(); }

    @Tool(name = "mesComptes", description = "Comptes bancaires du client et leurs soldes")
    public List<BankTools.Account> accounts() { return bank.accounts(customerId); }

    @Tool(name = "preparerDemandeCredit", description = """
            Prépare une nouvelle demande de crédit. N'enregistre rien : le client devra confirmer le récapitulatif.
            Transmets uniquement les valeurs que le client a données, sans jamais les inventer.""")
    public String prepare(@ToolParam(required = false, description = "Montant en MAD") BigDecimal montant,
                          @ToolParam(required = false, description = "Durée en mois") Integer dureeMois) {
        prepareDraft.accept(montant, dureeMois);
        return "Brouillon préparé. Le chatbot pose lui-même la question suivante.";
    }
}
