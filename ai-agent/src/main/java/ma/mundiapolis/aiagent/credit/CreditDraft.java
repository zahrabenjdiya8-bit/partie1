package ma.mundiapolis.aiagent.credit;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Brouillon d'une demande, gardé uniquement en mémoire du chatbot : tant que le client n'a pas confirmé,
 * rien n'est transmis au microservice de crédit.
 */
record CreditDraft(BigDecimal amount, Integer months, String confirmationKey, boolean sent, Instant updatedAt) {

    static CreditDraft empty() { return new CreditDraft(null, null, UUID.randomUUID().toString(), false, Instant.now()); }

    CreditDraft withAmount(BigDecimal value) { return new CreditDraft(value, months, confirmationKey, sent, Instant.now()); }

    CreditDraft withMonths(Integer value) { return new CreditDraft(amount, value, confirmationKey, sent, Instant.now()); }

    /** Transmission commencée : en cas de panne, on ne sait pas si la demande a été enregistrée. */
    CreditDraft markSent() { return new CreditDraft(amount, months, confirmationKey, true, Instant.now()); }

    boolean isComplete() { return amount != null && months != null; }
}
