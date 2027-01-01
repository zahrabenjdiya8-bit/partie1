package ma.mundiapolis.aiagent.mcp;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Point d'accès unique aux outils MCP (Streamable HTTP). Chaque requête porte le jeton du compte technique du
 * chatbot. Les connexions sont ouvertes à la demande : le chatbot démarre et répond même si un service est arrêté.
 */
@Component
@EnableConfigurationProperties(McpProperties.class)
public class McpToolGateway {

    private static final Logger log = LoggerFactory.getLogger(McpToolGateway.class);

    private final McpProperties properties;
    private final JsonMapper json;
    private final AuthorizedClientServiceOAuth2AuthorizedClientManager tokens;
    private final Map<String, McpSyncClient> clients = new ConcurrentHashMap<>();

    public McpToolGateway(McpProperties properties, JsonMapper json, ClientRegistrationRepository registrations,
                          OAuth2AuthorizedClientService authorizedClients) {
        this.properties = properties;
        this.json = json;
        this.tokens = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, authorizedClients);
    }

    public Set<String> servers() { return properties.servers().keySet(); }

    /** Client initialisé, ou {@link ServiceUnavailableException} si le service ne répond pas. */
    public McpSyncClient client(String server) {
        try {
            return clients.computeIfAbsent(server, this::connect);
        } catch (RuntimeException e) {
            log.warn("Connexion MCP impossible vers {} : {}", server, e.getMessage());
            throw new ServiceUnavailableException(server, e);
        }
    }

    public <T> T call(String server, String tool, Map<String, Object> arguments, Class<T> resultType) {
        McpSyncClient client = client(server);
        try {
            McpSchema.CallToolResult result = client.callTool(new McpSchema.CallToolRequest(tool, arguments));
            if (Boolean.TRUE.equals(result.isError()) || result.content().isEmpty()
                    || !(result.content().getFirst() instanceof McpSchema.TextContent text)) {
                throw new IllegalStateException("Réponse en erreur de l'outil " + tool);
            }
            return json.readValue(text.text(), resultType);
        } catch (RuntimeException e) {
            log.warn("Échec de l'outil MCP {} ({}) : {}", tool, server, e.getMessage());
            if (clients.remove(server, client)) client.close();
            throw new ServiceUnavailableException(server, e);
        }
    }

    private McpSyncClient connect(String server) {
        var transport = HttpClientStreamableHttpTransport.builder(properties.servers().get(server))
                .endpoint("/mcp")
                .connectTimeout(Duration.ofSeconds(3))
                .httpRequestCustomizer((request, method, uri, body, context) ->
                        request.setHeader("Authorization", "Bearer " + accessToken()))
                .build();
        McpSyncClient client = McpClient.sync(transport)
                .clientInfo(new McpSchema.Implementation("ebank-chatbot", "1.0.0"))
                .requestTimeout(properties.requestTimeout())
                .initializationTimeout(Duration.ofSeconds(8))
                .build();
        try {
            client.initialize();
            return client;
        } catch (RuntimeException e) {
            client.close();
            throw e;
        }
    }

    private String accessToken() {
        var authorized = tokens.authorize(OAuth2AuthorizeRequest
                .withClientRegistrationId("ebank").principal("ebank-chatbot").build());
        if (authorized == null) throw new IllegalStateException("Jeton de service refusé par Keycloak");
        return authorized.getAccessToken().getTokenValue();
    }

    @PreDestroy
    void close() { clients.values().forEach(McpSyncClient::close); }
}
