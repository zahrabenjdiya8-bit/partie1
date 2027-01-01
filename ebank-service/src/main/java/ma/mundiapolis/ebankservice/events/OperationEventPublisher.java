package ma.mundiapolis.ebankservice.events;

import ma.mundiapolis.ebankservice.domain.BankOperation;
import ma.mundiapolis.ebankservice.repository.BankOperationRepository;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.TimeUnit;

/**
 * Publie les opérations déjà enregistrées en base. Une opération n'est marquée publiée qu'après l'accusé de
 * réception de Kafka : une panne du broker ne bloque pas la banque et ne perd aucun événement.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "ebank.kafka.enabled", matchIfMissing = true)
public class OperationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OperationEventPublisher.class);

    private final BankOperationRepository operations;
    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;
    private final String topic;

    public OperationEventPublisher(BankOperationRepository operations, KafkaTemplate<String, String> kafka,
                                   JsonMapper json, @Value("${ebank.kafka.operations-topic}") String topic) {
        this.operations = operations;
        this.kafka = kafka;
        this.json = json;
        this.topic = topic;
    }

    @Bean
    static NewTopic operationsTopic(@Value("${ebank.kafka.operations-topic}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Scheduled(fixedDelay = 1000)
    void publishPending() {
        for (BankOperation operation : operations.findTop100ByPublishedFalseOrderByDate()) {
            try {
                kafka.send(topic, operation.getAccountId(), json.writeValueAsString(OperationEvent.of(operation)))
                        .get(10, TimeUnit.SECONDS);
                operation.markPublished();
                operations.save(operation);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.warn("Kafka indisponible, l'opération {} sera publiée plus tard : {}", operation.getId(), e.getMessage());
                return;
            }
        }
    }
}
