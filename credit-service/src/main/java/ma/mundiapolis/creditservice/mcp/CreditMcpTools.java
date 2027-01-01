package ma.mundiapolis.creditservice.mcp;

import ma.mundiapolis.creditservice.domain.Channel;
import ma.mundiapolis.creditservice.domain.ClientIdentity;
import ma.mundiapolis.creditservice.service.BusinessException;
import ma.mundiapolis.creditservice.service.CreditRequestService;
import ma.mundiapolis.creditservice.service.TelegramLinkService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Outils MCP du crédit, appelables uniquement par le compte technique du chatbot.
 * Le client est toujours retrouvé à partir de la conversation Telegram associée : aucun outil n'accepte
 * d'identité fournie dans le message.
 */
@Component
public class CreditMcpTools {

    private static final String CHAT = "Identifiant de la conversation Telegram, fourni par le chatbot";

    private final CreditRequestService credits;
    private final TelegramLinkService links;

    public CreditMcpTools(CreditRequestService credits, TelegramLinkService links) {
        this.credits = credits;
        this.links = links;
    }

    /** ok=false signale un refus métier ; message est alors présentable au client. */
    public record ClientResult(boolean ok, String message, Long customerId, String customerName) {}

    public record DepositResult(boolean ok, String message, String reference, String status) {}

    public record RequestSummary(String reference, BigDecimal montant, int dureeMois, String statut,
                                 Instant deposeeLe, String motif) {}

    public record RequestsResult(boolean ok, String message, List<RequestSummary> demandes) {}

    @Tool(name = "lierCompteTelegram", description = "Associe une conversation Telegram au client qui a généré le code dans Angular")
    public ClientResult link(@ToolParam(description = "Code à usage unique") String code,
                             @ToolParam(description = CHAT) String chatId) {
        try {
            return client(links.link(code, chatId).getClient());
        } catch (BusinessException e) {
            return new ClientResult(false, e.getMessage(), null, null);
        }
    }

    @Tool(name = "identifierClientTelegram", description = "Retourne le client associé à une conversation Telegram")
    public ClientResult identify(@ToolParam(description = CHAT) String chatId) {
        try {
            return client(links.requireClient(chatId));
        } catch (BusinessException e) {
            return new ClientResult(false, e.getMessage(), null, null);
        }
    }

    @Tool(name = "deposerDemandeCredit", description = "Enregistre une demande de crédit déjà confirmée explicitement par le client")
    public DepositResult submit(@ToolParam(description = CHAT) String chatId,
                                @ToolParam(description = "Montant en MAD") BigDecimal montant,
                                @ToolParam(description = "Durée en mois") Integer dureeMois,
                                @ToolParam(description = "Clé unique de la confirmation, pour éviter les doublons") String cleConfirmation) {
        try {
            if (cleConfirmation == null || cleConfirmation.isBlank()) {
                return new DepositResult(false, "La confirmation du client est obligatoire.", null, null);
            }
            var saved = credits.submit(links.requireClient(chatId), montant, dureeMois, Channel.TELEGRAM, cleConfirmation);
            return new DepositResult(true, "Demande enregistrée", saved.getReference(), saved.getStatus().label());
        } catch (BusinessException e) {
            return new DepositResult(false, e.getMessage(), null, null);
        }
    }

    @Tool(name = "consulterDemandesCredit", description = "Liste les demandes de crédit et leur statut pour le client associé à la conversation")
    public RequestsResult list(@ToolParam(description = CHAT) String chatId) {
        try {
            return new RequestsResult(true, "OK", credits.findMine(links.requireClient(chatId).sub()).stream()
                    .map(r -> new RequestSummary(r.getReference(), r.getAmount(), r.getDurationMonths(),
                            r.getStatus().label(), r.getCreatedAt(), r.getDecisionReason())).toList());
        } catch (BusinessException e) {
            return new RequestsResult(false, e.getMessage(), List.of());
        }
    }

    private static ClientResult client(ClientIdentity c) {
        return new ClientResult(true, "OK", c.customerId(), c.name());
    }
}
