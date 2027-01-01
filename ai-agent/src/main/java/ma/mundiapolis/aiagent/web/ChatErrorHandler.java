package ma.mundiapolis.aiagent.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Message lisible pour le client REST ; le détail technique reste dans les journaux. */
@RestControllerAdvice(assignableTypes = ChatRestController.class)
public class ChatErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatErrorHandler.class);

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    void accessDenied(org.springframework.security.access.AccessDeniedException e) { throw e; }

    @ExceptionHandler(Exception.class)
    ProblemDetail handle(Exception e) {
        log.error("Erreur de l'agent", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "L'assistant est indisponible. Vérifiez la clé GROQ_API_KEY et le démarrage des microservices.");
    }
}
