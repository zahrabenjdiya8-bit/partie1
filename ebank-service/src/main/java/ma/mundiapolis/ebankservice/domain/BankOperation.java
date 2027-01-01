package ma.mundiapolis.ebankservice.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bank_operations", indexes = @Index(columnList = "account_id, operation_date"))
public class BankOperation {

    @Id
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation_type", nullable = false)
    private OperationType type;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String label;

    @Column(name = "operation_date", nullable = false)
    private Instant date;

    /** Boîte d'envoi : l'événement Kafka est publié après l'enregistrement, avec reprise si Kafka est indisponible. */
    @JsonIgnore
    @Column(nullable = false)
    private boolean published;

    protected BankOperation() {
    }

    public BankOperation(String accountId, OperationType type, BigDecimal amount, String label, Instant date) {
        this.id = UUID.randomUUID();
        this.accountId = accountId;
        this.type = type;
        this.amount = amount;
        this.label = label;
        this.date = date;
    }

    /** Montant positif pour un crédit, négatif pour un débit. */
    public BigDecimal signedAmount() { return type == OperationType.CREDIT ? amount : amount.negate(); }

    public void markPublished() { this.published = true; }

    public UUID getId() { return id; }
    public String getAccountId() { return accountId; }
    public OperationType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getLabel() { return label; }
    public Instant getDate() { return date; }
}
