package ma.mundiapolis.statementservice.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Relevé mensuel ; la contrainte d'unicité garantit un seul relevé par compte et par mois. */
@Entity
@Table(name = "statements", uniqueConstraints =
        @UniqueConstraint(name = "uk_statement_account_month", columnNames = {"account_id", "statement_month"}))
public class Statement {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    /** Format AAAA-MM. */
    @Column(name = "statement_month", nullable = false, length = 7)
    private String month;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private String accountType;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal openingBalance;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal totalDebits;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal totalCredits;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal closingBalance;

    @Column(nullable = false)
    private Instant generatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "statement_lines", joinColumns = @JoinColumn(name = "statement_id"))
    @OrderColumn(name = "line_number")
    private List<StatementLine> lines = new ArrayList<>();

    protected Statement() {
    }

    public Statement(String accountId, String month, Long customerId, String accountType, BigDecimal openingBalance,
                     List<StatementLine> lines, Instant generatedAt) {
        this.accountId = accountId;
        this.month = month;
        this.customerId = customerId;
        this.accountType = accountType;
        this.openingBalance = openingBalance;
        this.lines.addAll(lines);
        this.totalDebits = lines.stream().map(StatementLine::debit).reduce(BigDecimal.ZERO, BigDecimal::add);
        this.totalCredits = lines.stream().map(StatementLine::credit).reduce(BigDecimal.ZERO, BigDecimal::add);
        this.closingBalance = openingBalance.add(totalCredits).subtract(totalDebits);
        this.generatedAt = generatedAt;
    }

    public UUID getId() { return id; }
    public String getAccountId() { return accountId; }
    public String getMonth() { return month; }
    public Long getCustomerId() { return customerId; }
    public String getAccountType() { return accountType; }
    public BigDecimal getOpeningBalance() { return openingBalance; }
    public BigDecimal getTotalDebits() { return totalDebits; }
    public BigDecimal getTotalCredits() { return totalCredits; }
    public BigDecimal getClosingBalance() { return closingBalance; }
    public Instant getGeneratedAt() { return generatedAt; }
    public List<StatementLine> getLines() { return lines; }
}
