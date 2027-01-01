package ma.mundiapolis.analyticsservice.controller;

import ma.mundiapolis.analyticsservice.streams.Granularity;
import ma.mundiapolis.analyticsservice.streams.OperationsTopology;
import ma.mundiapolis.analyticsservice.streams.PeriodStats;
import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.errors.StreamsNotStartedException;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Lit directement les cumuls tenus à jour par Kafka Streams. */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsRestController {

    private final ObjectProvider<StreamsBuilderFactoryBean> streams;

    public AnalyticsRestController(ObjectProvider<StreamsBuilderFactoryBean> streams) {
        this.streams = streams;
    }

    @GetMapping("/operations")
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<PeriodStats> operations(@RequestParam(defaultValue = "DAY") Granularity granularity) {
        StreamsBuilderFactoryBean factory = streams.getIfAvailable();
        KafkaStreams running = factory == null ? null : factory.getKafkaStreams();
        if (running == null) throw new InvalidStateStoreException("Kafka Streams n'est pas démarré");
        ReadOnlyKeyValueStore<String, PeriodStats> store = running.store(StoreQueryParameters.fromNameAndType(
                OperationsTopology.STATS_STORE, QueryableStoreTypes.<String, PeriodStats>keyValueStore()));
        List<PeriodStats> result = new ArrayList<>();
        try (var all = store.all()) {
            all.forEachRemaining(entry -> {
                if (entry.value.granularity() == granularity) result.add(entry.value);
            });
        }
        result.sort(Comparator.comparing(PeriodStats::period).reversed().thenComparing(PeriodStats::accountId));
        return result;
    }

    @ExceptionHandler({InvalidStateStoreException.class, StreamsNotStartedException.class})
    ProblemDetail notReady() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Les statistiques sont en cours de préparation. Réessayez dans quelques secondes.");
    }
}
