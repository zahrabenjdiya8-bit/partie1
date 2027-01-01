package ma.mundiapolis.aiagent.mcp;

/** Le microservice derrière un outil MCP est injoignable ou en erreur technique. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String server, Throwable cause) {
        super("Service " + server + " indisponible", cause);
    }
}
