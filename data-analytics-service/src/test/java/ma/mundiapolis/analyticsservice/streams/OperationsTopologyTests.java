package ma.mundiapolis.analyticsservice.streams;

import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TopologyTestDriver;
import org.apache.kafka.streams.state.KeyValueStore;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.ZoneId;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class OperationsTopologyTests {

    @Test
    void aggregatesByAccountAndPeriodOnceAndSkipsInvalidEvents() {
        StreamsBuilder builder = new StreamsBuilder();
        OperationsTopology.define(builder, JsonMapper.builder().build(), "ops", ZoneId.of("Africa/Casablanca"));
        Properties config = new Properties();
        config.put(StreamsConfig.APPLICATION_ID_CONFIG, "test");
        config.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "unused:9092");
        try (var driver = new TopologyTestDriver(builder.build(), config)) {
            var input = driver.createInputTopic("ops", new StringSerializer(), new StringSerializer());
            input.pipeInput("A", event("1", "A", "CREDIT", "100.50", "2026-11-05T10:00:00Z"));
            input.pipeInput("A", event("2", "A", "DEBIT", "40.25", "2026-11-05T12:00:00Z"));
            input.pipeInput("A", event("2", "A", "DEBIT", "40.25", "2026-11-05T12:00:00Z"));
            input.pipeInput("A", "pas du json");
            input.pipeInput("A", "{}");
            input.pipeInput("A", event("3", "A", "DEBIT", "10", "2026-10-09T10:00:00Z"));
            input.pipeInput("B", event("4", "B", "CREDIT", "7", "2026-11-05T10:00:00Z"));

            KeyValueStore<String, PeriodStats> store = driver.getKeyValueStore(OperationsTopology.STATS_STORE);
            PeriodStats november = store.get("A|MONTH|2026-11");
            assertThat(november.operations()).isEqualTo(2);
            assertThat(november.totalDebits()).isEqualByComparingTo("40.25");
            assertThat(november.totalCredits()).isEqualByComparingTo("100.50");
            assertThat(store.get("A|MONTH|2026-10").operations()).isEqualTo(1);
            assertThat(store.get("A|DAY|2026-11-05").operations()).isEqualTo(2);
            assertThat(store.get("B|MONTH|2026-11").totalCredits()).isEqualByComparingTo("7");
        }
    }

    private static String event(String id, String account, String type, String amount, String date) {
        return "{\"operationId\":\"%s\",\"accountId\":\"%s\",\"type\":\"%s\",\"amount\":%s,\"date\":\"%s\"}"
                .formatted(id, account, type, amount, date);
    }
}
