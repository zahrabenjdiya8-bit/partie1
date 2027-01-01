package ma.mundiapolis.statementservice.controller;

import ma.mundiapolis.statementservice.batch.StatementJobLauncher;
import ma.mundiapolis.statementservice.domain.Statement;
import ma.mundiapolis.statementservice.domain.StatementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/statements")
public class StatementRestController {

    private static final Logger log = LoggerFactory.getLogger(StatementRestController.class);

    private final StatementRepository statements;
    private final StatementJobLauncher launcher;
    private final StatementPdf pdf;

    public StatementRestController(StatementRepository statements, StatementJobLauncher launcher, StatementPdf pdf) {
        this.statements = statements;
        this.launcher = launcher;
        this.pdf = pdf;
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CLIENT')")
    public List<Statement> mine(@AuthenticationPrincipal Jwt jwt) {
        return statements.findByCustomerIdOrderByMonthDescAccountId(customerId(jwt));
    }

    @GetMapping("/{id}/pdf")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<byte[]> download(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        Statement statement = statements.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Relevé introuvable"));
        if (!statement.getCustomerId().equals(customerId(jwt))) {
            throw new AccessDeniedException("Ce relevé appartient à un autre client.");
        }
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("releve-" + statement.getMonth() + "-" + statement.getAccountId().substring(0, 8) + ".pdf")
                        .build().toString())
                .body(pdf.render(statement));
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<Statement> byMonth(@RequestParam YearMonth month) {
        return statements.findByMonthOrderByCustomerIdAscAccountIdAsc(month.toString());
    }

    @PostMapping("/generate")
    @PreAuthorize("hasRole('CONSEILLER')")
    public StatementJobLauncher.Result generate(@RequestParam YearMonth month) {
        return launcher.generate(month);
    }

    private static Long customerId(Jwt jwt) {
        if (jwt.getClaim("customer_id") instanceof Number id) return id.longValue();
        throw new AccessDeniedException("Ce compte n'est rattaché à aucun client E-Bank.");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalid(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail failed(IllegalStateException e) {
        log.error("Génération des relevés impossible", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "La génération des relevés a échoué. Vérifiez que ebank-service est démarré, puis relancez.");
    }
}
