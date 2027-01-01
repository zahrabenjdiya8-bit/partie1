package ma.mundiapolis.aiagent.credit;

import ma.mundiapolis.aiagent.agent.EbankAgent;
import ma.mundiapolis.aiagent.mcp.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Dialogue Telegram. Le parcours de dépôt est déterministe (montant → durée → récapitulatif → confirmation) :
 * le LLM n'intervient que pour les questions libres et ne peut jamais confirmer à la place du client.
 */
@Service
public class TelegramConversation {

    private static final Logger log = LoggerFactory.getLogger(TelegramConversation.class);
    private static final Pattern AMOUNT = Pattern.compile("\\d{1,12}([.,]\\d{1,2})?");
    private static final Pattern MONTHS = Pattern.compile("\\d{1,3}");
    private static final List<String> CONFIRM_BUTTONS = List.of("Confirmer", "Annuler");

    static final String HELP = """
            Commandes disponibles :
            /credit - déposer une demande de crédit
            /demandes - suivre mes demandes
            /comptes - consulter mes comptes
            /annuler - abandonner la demande en cours""";
    static final String NOT_LINKED = """
            Ce compte Telegram n'est pas encore associé à E-Bank.
            Connectez-vous à votre espace E-Bank, ouvrez « Telegram », générez un code, puis envoyez ici :
            /lier VOTRE_CODE""";

    public record Reply(String text, List<String> buttons) {
        public static Reply of(String text) { return new Reply(text, List.of()); }
    }

    private final BankTools bank;
    private final EbankAgent agent;
    private final Duration draftValidity;
    private final Map<String, CreditDraft> drafts = new ConcurrentHashMap<>();

    public TelegramConversation(BankTools bank, EbankAgent agent,
                                @Value("${ebank.telegram.draft-validity}") Duration draftValidity) {
        this.bank = bank;
        this.agent = agent;
        this.draftValidity = draftValidity;
    }

    public synchronized Reply handle(String chatId, String rawText) {
        String text = rawText.strip();
        drafts.computeIfPresent(chatId, (id, d) -> d.updatedAt().plus(draftValidity).isBefore(Instant.now()) ? null : d);
        try {
            return respond(chatId, text);
        } catch (ServiceUnavailableException e) {
            log.warn("Conversation {} : {}", chatId, e.getMessage());
            CreditDraft draft = drafts.get(chatId);
            if (draft != null && draft.isComplete()) {
                // La clé de confirmation est conservée : confirmer à nouveau ne crée jamais de doublon
                return new Reply("Le service est momentanément indisponible et l'enregistrement de votre demande n'est pas "
                        + "confirmé. Appuyez de nouveau sur « Confirmer » dans quelques instants : elle ne sera "
                        + "enregistrée qu'une seule fois.", CONFIRM_BUTTONS);
            }
            return Reply.of("Le service est momentanément indisponible. Réessayez dans quelques instants.");
        }
    }

    private Reply respond(String chatId, String text) {
        String[] words = text.split("\\s+", 2);
        String command = words[0].toLowerCase(Locale.ROOT).replaceFirst("@.*", "");
        String argument = words.length > 1 ? words[1] : "";
        switch (command) {
            case "/start", "/lier" -> {
                if (!argument.isBlank()) return link(chatId, argument);
                if (command.equals("/lier")) return Reply.of(NOT_LINKED);
                BankTools.Client client = bank.identify(chatId);
                return Reply.of(client.ok() ? "Bonjour " + client.customerName() + " !\n" + HELP : NOT_LINKED);
            }
            case "/aide", "/help" -> { return Reply.of(HELP); }
            case "/annuler", "annuler" -> {
                return abandon(chatId);
            }
            default -> { }
        }

        BankTools.Client client = bank.identify(chatId);
        if (!client.ok()) {
            drafts.remove(chatId);
            return Reply.of(NOT_LINKED);
        }
        switch (command) {
            case "/credit" -> {
                drafts.put(chatId, CreditDraft.empty());
                return nextQuestion(chatId);
            }
            case "/demandes", "/statut" -> { return requests(chatId); }
            case "/comptes" -> { return accounts(client.customerId()); }
            default -> { }
        }
        if (command.startsWith("/")) return Reply.of("Commande inconnue.\n" + HELP);

        CreditDraft draft = drafts.get(chatId);
        return draft != null ? continueDraft(chatId, draft, text) : askAgent(chatId, client.customerId(), text);
    }

    private Reply link(String chatId, String code) {
        drafts.remove(chatId);
        BankTools.Client client = bank.link(chatId, code);
        return Reply.of(client.ok()
                ? "Compte associé à " + client.customerName() + ".\n" + HELP
                : client.message());
    }

    private Reply continueDraft(String chatId, CreditDraft draft, String text) {
        String compact = text.replaceAll("[\\s\\u00A0\\u202F]", "").toLowerCase(Locale.ROOT);
        if (draft.amount() == null) {
            String value = compact.replaceFirst("(mad|dhs?|dirhams?)$", "");
            if (!AMOUNT.matcher(value).matches()) {
                return Reply.of("Je n'ai pas compris ce montant. Indiquez un nombre, par exemple 50000.");
            }
            drafts.put(chatId, draft.withAmount(new BigDecimal(value.replace(',', '.'))));
            return nextQuestion(chatId);
        }
        if (draft.months() == null) {
            String value = compact.replaceFirst("mois$", "");
            if (!MONTHS.matcher(value).matches()) {
                return Reply.of("Je n'ai pas compris cette durée. Indiquez un nombre de mois, par exemple 24.");
            }
            drafts.put(chatId, draft.withMonths(Integer.valueOf(value)));
            return nextQuestion(chatId);
        }
        if (compact.equals("confirmer") || compact.equals("oui") || compact.equals("jeconfirme")) {
            drafts.put(chatId, draft.markSent());
            BankTools.Deposit deposit = bank.deposit(chatId, draft.amount(), draft.months(), draft.confirmationKey());
            drafts.remove(chatId);
            return Reply.of(deposit.ok()
                    ? "Demande enregistrée.\nRéférence : " + deposit.reference() + "\nStatut : " + deposit.status()
                    : "Demande non enregistrée : " + deposit.message() + "\nEnvoyez /credit pour recommencer.");
        }
        if (compact.equals("non")) return abandon(chatId);
        return nextQuestion(chatId);
    }

    private Reply abandon(String chatId) {
        CreditDraft draft = drafts.remove(chatId);
        if (draft == null) return Reply.of("Aucune demande en cours.");
        return Reply.of(draft.sent()
                ? "Le dépôt avait déjà été transmis avant la panne. Vérifiez avec /demandes s'il a été enregistré."
                : "Demande abandonnée. Rien n'a été enregistré.");
    }

    private Reply nextQuestion(String chatId) {
        CreditDraft draft = drafts.get(chatId);
        if (draft.amount() == null) return Reply.of("Quel montant souhaitez-vous emprunter, en MAD ?");
        if (draft.months() == null) return Reply.of("Sur combien de mois ?");
        return new Reply("Récapitulatif de votre demande :\n- Montant : " + money(draft.amount()) + " MAD\n- Durée : "
                + draft.months() + " mois\n\nRien n'est encore enregistré. Confirmez-vous le dépôt ?", CONFIRM_BUTTONS);
    }

    private Reply requests(String chatId) {
        BankTools.Requests result = bank.requests(chatId);
        if (result.demandes().isEmpty()) return Reply.of("Vous n'avez aucune demande de crédit.");
        StringBuilder text = new StringBuilder("Vos demandes de crédit :");
        result.demandes().stream().limit(20).forEach(r -> {
            text.append("\n\n").append(r.reference()).append(" - ").append(r.statut())
                    .append("\n").append(money(r.montant())).append(" MAD sur ").append(r.dureeMois()).append(" mois");
            if (r.motif() != null) text.append("\nMotif : ").append(r.motif());
        });
        return Reply.of(text.toString());
    }

    private Reply accounts(Long customerId) {
        List<BankTools.Account> accounts = bank.accounts(customerId);
        if (accounts.isEmpty()) return Reply.of("Vous n'avez aucun compte.");
        StringBuilder text = new StringBuilder("Vos comptes :");
        accounts.forEach(a -> text.append("\n- ").append("SAVINGS".equals(a.type()) ? "Épargne" : "Courant")
                .append(" : ").append(money(a.soldeMad())).append(" MAD"));
        return Reply.of(text.toString());
    }

    private Reply askAgent(String chatId, Long customerId, String text) {
        ClientTools tools = new ClientTools(bank, chatId, customerId,
                (amount, months) -> drafts.put(chatId, CreditDraft.empty().withAmount(amount).withMonths(months)));
        String answer;
        try {
            answer = agent.askAsClient("telegram-" + chatId, text, tools);
        } catch (RuntimeException e) {
            log.warn("LLM indisponible : {}", e.getMessage());
            answer = null;
        }
        // Le récapitulatif vient toujours du brouillon réel, pas du texte généré
        if (drafts.containsKey(chatId)) return nextQuestion(chatId);
        return Reply.of(answer == null || answer.isBlank()
                ? "Je ne peux pas répondre aux questions libres pour le moment.\n" + HELP : answer);
    }

    private static String money(BigDecimal value) {
        return String.format(Locale.US, "%,.2f", value).replace(',', ' ');
    }
}
