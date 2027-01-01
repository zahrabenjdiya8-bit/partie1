package ma.mundiapolis.analyticsservice.streams;

import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import tools.jackson.databind.json.JsonMapper;

final class JsonSerde {

    private JsonSerde() {
    }

    static <T> Serde<T> of(Class<T> type, JsonMapper json) {
        return Serdes.serdeFrom(
                (topic, value) -> value == null ? null : json.writeValueAsBytes(value),
                (topic, bytes) -> bytes == null ? null : json.readValue(bytes, type));
    }
}
