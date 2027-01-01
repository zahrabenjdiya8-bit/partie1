package ma.mundiapolis.statementservice.batch;

import ma.mundiapolis.statementservice.client.AccountMonth;
import ma.mundiapolis.statementservice.client.AccountMonth.OperationType;
import ma.mundiapolis.statementservice.domain.Statement;
import ma.mundiapolis.statementservice.domain.StatementLine;
import ma.mundiapolis.statementservice.domain.StatementRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;

/** Traitement : calcule les totaux et prépare un relevé. Un relevé déjà généré est écarté (compté « filtré »). */
@Component
@StepScope
public class StatementProcessor implements ItemProcessor<AccountMonth, Statement> {

    private final StatementRepository statements;
    private final String month;

    public StatementProcessor(StatementRepository statements, @Value("#{jobParameters['month']}") String month) {
        this.statements = statements;
        this.month = month;
    }

    @Override
    public Statement process(AccountMonth account) {
        if (statements.existsByAccountIdAndMonth(account.accountId(), month)) return null;
        var lines = account.operations().stream().map(o -> new StatementLine(o.date(), o.label(),
                o.type() == OperationType.DEBIT ? o.amount() : BigDecimal.ZERO,
                o.type() == OperationType.CREDIT ? o.amount() : BigDecimal.ZERO)).toList();
        return new Statement(account.accountId(), month, account.customerId(), account.accountType(),
                account.openingBalance(), lines, Instant.now());
    }
}
