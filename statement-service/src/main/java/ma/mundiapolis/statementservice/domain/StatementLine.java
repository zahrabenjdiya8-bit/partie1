package ma.mundiapolis.statementservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.time.Instant;

@Embeddable
public record StatementLine(
        @Column(name = "operation_date", nullable = false) Instant date,
        @Column(nullable = false) String label,
        @Column(nullable = false, precision = 15, scale = 2) BigDecimal debit,
        @Column(nullable = false, precision = 15, scale = 2) BigDecimal credit) {
}
