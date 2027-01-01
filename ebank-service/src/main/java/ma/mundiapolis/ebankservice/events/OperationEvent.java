package ma.mundiapolis.ebankservice.events;

import ma.mundiapolis.ebankservice.domain.BankOperation;
import ma.mundiapolis.ebankservice.domain.OperationType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Contrat JSON du topic bank-operations ; la clé du message est l'identifiant du compte. */
public record OperationEvent(UUID operationId, String accountId, OperationType type, BigDecimal amount, Instant date) {

    static OperationEvent of(BankOperation o) {
        return new OperationEvent(o.getId(), o.getAccountId(), o.getType(), o.getAmount(), o.getDate());
    }
}
