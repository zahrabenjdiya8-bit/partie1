package ma.mundiapolis.ebankservice.service;

import ma.mundiapolis.ebankservice.domain.BankAccount;
import ma.mundiapolis.ebankservice.domain.BankOperation;
import ma.mundiapolis.ebankservice.domain.OperationType;
import ma.mundiapolis.ebankservice.repository.BankAccountRepository;
import ma.mundiapolis.ebankservice.repository.BankOperationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
public class BankOperationService {

    private final BankAccountRepository accounts;
    private final BankOperationRepository operations;
    private final ZoneId zone;

    public BankOperationService(BankAccountRepository accounts, BankOperationRepository operations,
                                @Value("${ebank.zone}") ZoneId zone) {
        this.accounts = accounts;
        this.operations = operations;
        this.zone = zone;
    }

    public record AccountMonth(String accountId, Long customerId, String accountType, BigDecimal openingBalance,
                               List<BankOperation> operations) {}

    @Transactional
    public BankOperation record(String accountId, OperationType type, BigDecimal amount, String label) {
        BankAccount account = accounts.findForUpdate(accountId)
                .orElseThrow(() -> new BankAccountNotFoundException(accountId));
        BankOperation operation = new BankOperation(accountId, type, amount, label.strip(), Instant.now());
        BigDecimal balance = account.getBalance().add(operation.signedAmount());
        if (balance.signum() < 0) {
            throw new InsufficientBalanceException();
        }
        account.setBalance(balance);
        return operations.save(operation);
    }

    @Transactional(readOnly = true)
    public List<BankOperation> findByAccount(String accountId) {
        return operations.findByAccountIdOrderByDateDesc(accountId);
    }

    /** Comptes ayant au moins une opération dans le mois, avec le solde reconstitué au premier jour. */
    @Transactional(readOnly = true)
    public List<AccountMonth> monthlyActivity(YearMonth month) {
        Instant from = month.atDay(1).atStartOfDay(zone).toInstant();
        Instant to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();
        List<AccountMonth> result = new ArrayList<>();
        for (String accountId : operations.findActiveAccountIds(from, to)) {
            BankAccount account = accounts.findById(accountId)
                    .orElseThrow(() -> new BankAccountNotFoundException(accountId));
            List<BankOperation> since = operations.findSince(accountId, from);
            BigDecimal opening = since.stream().map(BankOperation::signedAmount)
                    .reduce(account.getBalance(), BigDecimal::subtract);
            result.add(new AccountMonth(accountId, account.getCustomerId(), account.getType(), opening,
                    since.stream().filter(o -> o.getDate().isBefore(to)).toList()));
        }
        return result;
    }
}
