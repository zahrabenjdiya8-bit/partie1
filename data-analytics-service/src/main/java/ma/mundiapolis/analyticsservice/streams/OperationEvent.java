package ma.mundiapolis.analyticsservice.streams;

import java.math.BigDecimal;
import java.time.Instant;

/** Événement publié par ebank-service après l'enregistrement d'une opération. */
public record OperationEvent(String operationId, String accountId, Type type, BigDecimal amount, Instant date) {

    public enum Type { DEBIT, CREDIT }

    boolean isComplete() {
        return operationId != null && accountId != null && type != null && amount != null && date != null;
    }
}
