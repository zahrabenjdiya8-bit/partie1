package ma.mundiapolis.ebankservice.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bank_accounts")
public class BankAccount {

    @Id
    private String id;

    private Instant createdAt;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal balance;

    @NotBlank
    private String type;

    @NotNull
    private Long customerId;

    protected BankAccount() {
    }

    public BankAccount(Long customerId, String type, BigDecimal balance) {
        this.id = UUID.randomUUID().toString();
        this.createdAt = Instant.now();
        this.customerId = customerId;
        this.type = type;
        this.balance = balance;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
}
