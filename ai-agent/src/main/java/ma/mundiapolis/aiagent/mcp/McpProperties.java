package ma.mundiapolis.aiagent.mcp;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Map;

@ConfigurationProperties("ebank.mcp")
public record McpProperties(Duration requestTimeout, Map<String, String> servers) {
}
