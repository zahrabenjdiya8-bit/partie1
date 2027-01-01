package ma.mundiapolis.creditservice.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "credit_requests")
public class CreditRequest {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String reference;

    /** Identifiant Keycloak (sub) du client propriétaire de la demande. */
    @Column(nullable = false)
    private String ownerSub;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private int durationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant decidedAt;
    private String decidedBy;

    @Column(length = 500)
    private String decisionReason;

    /** Évite un second enregistrement si le même dépôt confirmé est transmis deux fois. */
    @Column(unique = true)
    private String idempotencyKey;

    /** Verrou optimiste : deux conseillers ne peuvent pas décider en même temps. */
    @Version
    private Long version;

    protected CreditRequest() {
    }

    public CreditRequest(String reference, ClientIdentity owner, BigDecimal amount, int durationMonths,
                         Channel channel, String idempotencyKey, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.reference = reference;
        this.ownerSub = owner.sub();
        this.customerId = owner.customerId();
        this.customerName = owner.name();
        this.amount = amount;
        this.durationMonths = durationMonths;
        this.channel = channel;
        this.idempotencyKey = idempotencyKey;
        this.status = CreditStatus.EN_ATTENTE;
        this.createdAt = createdAt;
    }

    public boolean isPending() { return status == CreditStatus.EN_ATTENTE; }

    public void decide(CreditStatus decision, String reason, String adviser, Instant at) {
        if (!isPending() || decision == CreditStatus.EN_ATTENTE) {
            throw new IllegalStateException("Décision impossible sur la demande " + reference);
        }
        this.status = decision;
        this.decisionReason = reason;
        this.decidedBy = adviser;
        this.decidedAt = at;
    }

    public String getReference() { return reference; }
    public String getOwnerSub() { return ownerSub; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public BigDecimal getAmount() { return amount; }
    public int getDurationMonths() { return durationMonths; }
    public Channel getChannel() { return channel; }
    public CreditStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecidedBy() { return decidedBy; }
    public String getDecisionReason() { return decisionReason; }
}
