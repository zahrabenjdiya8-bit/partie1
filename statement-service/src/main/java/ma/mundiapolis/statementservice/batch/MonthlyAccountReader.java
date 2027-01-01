package ma.mundiapolis.statementservice.batch;

import ma.mundiapolis.statementservice.client.AccountMonth;
import ma.mundiapolis.statementservice.client.EbankClient;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.Iterator;

/** Lecture : comptes ayant au moins une opération sur le mois passé en paramètre du job. */
@Component
@StepScope
public class MonthlyAccountReader implements ItemReader<AccountMonth> {

    private final EbankClient ebank;
    private final YearMonth month;
    private Iterator<AccountMonth> accounts;

    public MonthlyAccountReader(EbankClient ebank, @Value("#{jobParameters['month']}") String month) {
        this.ebank = ebank;
        this.month = YearMonth.parse(month);
    }

    @Override
    public AccountMonth read() {
        if (accounts == null) accounts = ebank.monthlyActivity(month).iterator();
        return accounts.hasNext() ? accounts.next() : null;
    }
}
