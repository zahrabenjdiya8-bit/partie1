package ma.mundiapolis.aiagent.mcp;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Diagnostic : liste les outils exposés par chaque serveur MCP, sans passer par le LLM. */
@RestController
@RequestMapping("/mcp-client")
@PreAuthorize("hasRole('CONSEILLER')")
public class McpClientTestController {

    private final McpToolGateway gateway;

    public McpClientTestController(McpToolGateway gateway) {
        this.gateway = gateway;
    }

    @GetMapping("/tools")
    public Map<String, Object> tools() {
        Map<String, Object> result = new TreeMap<>();
        for (String server : gateway.servers()) {
            try {
                result.put(server, gateway.client(server).listTools().tools().stream()
                        .map(t -> Map.of("name", t.name(), "description", String.valueOf(t.description()))).toList());
            } catch (ServiceUnavailableException e) {
                result.put(server, List.of(Map.of("erreur", e.getMessage())));
            }
        }
        return result;
    }
}
