package ma.mundiapolis.statementservice.client;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Compte actif sur le mois et ses opérations, tels que fournis par ebank-service. */
public record AccountMonth(String accountId, Long customerId, String accountType, BigDecimal openingBalance,
                           List<Operation> operations) {

    public enum OperationType { DEBIT, CREDIT }

    public record Operation(Instant date, String label, OperationType type, BigDecimal amount) {}
}
