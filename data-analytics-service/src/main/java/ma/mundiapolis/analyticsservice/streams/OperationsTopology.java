package ma.mundiapolis.analyticsservice.streams;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.processor.api.FixedKeyProcessor;
import org.apache.kafka.streams.processor.api.FixedKeyProcessorContext;
import org.apache.kafka.streams.processor.api.FixedKeyRecord;
import org.apache.kafka.streams.state.KeyValueStore;
import org.apache.kafka.streams.state.Stores;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.config.TopicBuilder;
import tools.jackson.databind.json.JsonMapper;

import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

/**
 * bank-operations (clé = compte) → dédoublonnage → regroupement par compte et par période → cumuls.
 * La période est calculée d'après la date de l'opération : un événement reçu en retard est compté au bon mois.
 */
@Configuration
@EnableKafkaStreams
@ConditionalOnProperty(name = "ebank.kafka.enabled", matchIfMissing = true)
public class OperationsTopology {

    public static final String STATS_STORE = "operation-stats";
    static final String SEEN_STORE = "seen-operations";
    private static final Logger log = LoggerFactory.getLogger(OperationsTopology.class);

    @Bean
    NewTopic operationsTopic(@Value("${ebank.kafka.operations-topic}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Autowired
    void build(StreamsBuilder builder, JsonMapper json, @Value("${ebank.kafka.operations-topic}") String topic,
               @Value("${ebank.zone}") ZoneId zone) {
        define(builder, json, topic, zone);
    }

    static void define(StreamsBuilder builder, JsonMapper json, String topic, ZoneId zone) {
        Serde<OperationEvent> eventSerde = JsonSerde.of(OperationEvent.class, json);
        builder.addStateStore(Stores.keyValueStoreBuilder(
                Stores.persistentKeyValueStore(SEEN_STORE), Serdes.String(), Serdes.Long()));

        builder.stream(topic, Consumed.with(Serdes.String(), Serdes.String()))
                .flatMapValues(value -> parse(value, json))
                .processValues(IgnoreDuplicates::new, SEEN_STORE)
                .flatMap((account, event) -> Arrays.stream(Granularity.values())
                        .map(g -> KeyValue.pair(event.accountId() + "|" + g + "|" + g.periodOf(event.date(), zone), event))
                        .toList())
                .groupByKey(Grouped.with("by-account-and-period", Serdes.String(), eventSerde))
                .aggregate(PeriodStats::empty, (key, event, stats) -> stats.add(key, event),
                        Materialized.<String, PeriodStats, KeyValueStore<Bytes, byte[]>>as(STATS_STORE)
                                .withKeySerde(Serdes.String()).withValueSerde(JsonSerde.of(PeriodStats.class, json)));
    }

    private static List<OperationEvent> parse(String value, JsonMapper json) {
        try {
            OperationEvent event = json.readValue(value, OperationEvent.class);
            if (event != null && event.isComplete()) return List.of(event);
        } catch (RuntimeException e) {
            log.debug("Message illisible", e);
        }
        log.warn("Événement ignoré car invalide");
        return List.of();
    }

    /** ebank-service peut republier un événement après une panne : chaque opération n'est comptée qu'une fois. */
    private static final class IgnoreDuplicates implements FixedKeyProcessor<String, OperationEvent, OperationEvent> {

        private FixedKeyProcessorContext<String, OperationEvent> context;
        private KeyValueStore<String, Long> seen;

        @Override
        public void init(FixedKeyProcessorContext<String, OperationEvent> context) {
            this.context = context;
            this.seen = context.getStateStore(SEEN_STORE);
        }

        @Override
        public void process(FixedKeyRecord<String, OperationEvent> record) {
            if (seen.putIfAbsent(record.value().operationId(), record.timestamp()) == null) {
                context.forward(record);
            }
        }
    }
}
