package ma.mundiapolis.statementservice.batch;

import ma.mundiapolis.statementservice.client.AccountMonth;
import ma.mundiapolis.statementservice.domain.Statement;
import ma.mundiapolis.statementservice.domain.StatementRepository;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class StatementJobConfig {

    @Bean
    Job statementJob(JobRepository repository, Step statementStep) {
        return new JobBuilder("monthlyStatements", repository).start(statementStep).build();
    }

    @Bean
    Step statementStep(JobRepository repository, PlatformTransactionManager transactions, MonthlyAccountReader reader,
                       StatementProcessor processor, StatementRepository statements) {
        return new StepBuilder("generateStatements", repository)
                .<AccountMonth, Statement>chunk(20)
                .transactionManager(transactions)
                .reader(reader)
                .processor(processor)
                // Écriture : la contrainte d'unicité (compte, mois) reste la garantie finale contre les doublons
                .writer(chunk -> statements.saveAllAndFlush(chunk.getItems()))
                .build();
    }
}
