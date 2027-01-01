package ma.mundiapolis.statementservice.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.time.ZoneId;

@Service
public class StatementJobLauncher {

    private static final Logger log = LoggerFactory.getLogger(StatementJobLauncher.class);

    private final JobOperator jobs;
    private final Job statementJob;
    private final ZoneId zone;

    public StatementJobLauncher(JobOperator jobs, Job statementJob, @Value("${ebank.zone}") ZoneId zone) {
        this.jobs = jobs;
        this.statementJob = statementJob;
        this.zone = zone;
    }

    public record Result(String month, long accountsRead, long created, long alreadyExisting) {}

    /** Planification mensuelle : relevés du mois qui vient de se terminer. */
    @Scheduled(cron = "${ebank.statements.cron}", zone = "${ebank.zone}")
    void generatePreviousMonth() {
        log.info("Relevés mensuels : {}", generate(YearMonth.now(zone).minusMonths(1)));
    }

    /** Le paramètre « run » autorise une relance pour le même mois ; elle ne crée aucun doublon. */
    public synchronized Result generate(YearMonth month) {
        if (!month.isBefore(YearMonth.now(zone))) {
            throw new IllegalArgumentException("Un relevé ne peut être généré que pour un mois terminé.");
        }
        JobExecution execution;
        try {
            execution = jobs.start(statementJob, new JobParametersBuilder()
                    .addString("month", month.toString())
                    .addLong("run", System.currentTimeMillis()).toJobParameters());
        } catch (Exception e) {
            throw new IllegalStateException("Le job des relevés n'a pas pu démarrer", e);
        }
        if (execution.getStatus() != BatchStatus.COMPLETED) {
            throw new IllegalStateException("Le job des relevés a échoué : " + execution.getStatus());
        }
        long read = 0, created = 0, filtered = 0;
        for (var step : execution.getStepExecutions()) {
            read += step.getReadCount();
            created += step.getWriteCount();
            filtered += step.getFilterCount();
        }
        return new Result(month.toString(), read, created, filtered);
    }
}
