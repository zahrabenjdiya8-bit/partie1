package ma.mundiapolis.ebankservice;

import ma.mundiapolis.ebankservice.domain.BankAccount;
import ma.mundiapolis.ebankservice.domain.BankOperation;
import ma.mundiapolis.ebankservice.domain.OperationType;
import ma.mundiapolis.ebankservice.repository.BankAccountRepository;
import ma.mundiapolis.ebankservice.repository.BankOperationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

/** Données fictives : comptes et opérations des deux mois précédents. Le solde affiché tient compte de ces opérations. */
@Component
public class DemoData implements CommandLineRunner {

    private final BankAccountRepository accounts;
    private final BankOperationRepository operations;
    private final ZoneId zone;

    public DemoData(BankAccountRepository accounts, BankOperationRepository operations,
                    @Value("${ebank.zone}") ZoneId zone) {
        this.accounts = accounts;
        this.operations = operations;
        this.zone = zone;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (accounts.count() > 0) return;
        BankAccount mohamed = accounts.save(new BankAccount(1L, "CURRENT", new BigDecimal("15000.00")));
        accounts.save(new BankAccount(1L, "SAVINGS", new BigDecimal("28000.00")));
        BankAccount imane = accounts.save(new BankAccount(2L, "CURRENT", new BigDecimal("9700.00")));
        accounts.save(new BankAccount(3L, "SAVINGS", new BigDecimal("41000.00")));

        YearMonth lastMonth = YearMonth.now(zone).minusMonths(1);
        for (YearMonth month : List.of(lastMonth.minusMonths(1), lastMonth)) {
            add(mohamed, month, 1, OperationType.CREDIT, "9000.00", "Virement salaire");
            add(mohamed, month, 5, OperationType.DEBIT, "3500.00", "Loyer");
            add(mohamed, month, 12, OperationType.DEBIT, "820.50", "Courses");
            add(mohamed, month, 20, OperationType.DEBIT, "450.00", "Électricité et eau");
            add(imane, month, 2, OperationType.CREDIT, "7200.00", "Virement salaire");
            add(imane, month, 15, OperationType.DEBIT, "1999.99", "Achat en ligne");
        }
    }

    private void add(BankAccount account, YearMonth month, int day, OperationType type, String amount, String label) {
        operations.save(new BankOperation(account.getId(), type, new BigDecimal(amount), label,
                month.atDay(day).atTime(10, 0).atZone(zone).toInstant()));
    }
}
