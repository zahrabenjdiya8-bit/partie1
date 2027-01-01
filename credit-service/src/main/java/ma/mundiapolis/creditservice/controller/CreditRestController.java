package ma.mundiapolis.creditservice.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.mundiapolis.creditservice.domain.Channel;
import ma.mundiapolis.creditservice.domain.ClientIdentity;
import ma.mundiapolis.creditservice.domain.CreditStatus;
import ma.mundiapolis.creditservice.service.CreditDashboard;
import ma.mundiapolis.creditservice.service.CreditRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/credits")
public class CreditRestController {

    private final CreditRequestService service;

    public CreditRestController(CreditRequestService service) {
        this.service = service;
    }

    public record SubmitRequest(@NotNull BigDecimal amount, @NotNull Integer durationMonths) {}

    public record DecisionRequest(@NotNull CreditStatus decision, @NotBlank @Size(max = 500) String reason) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CreditView submit(@Valid @RequestBody SubmitRequest body, @AuthenticationPrincipal Jwt jwt) {
        return CreditView.of(service.submit(ClientIdentity.from(jwt), body.amount(), body.durationMonths(),
                Channel.ANGULAR, null));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditView> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.findMine(jwt.getSubject()).stream().map(CreditView::of).toList();
    }

    @GetMapping("/{reference}")
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public CreditView findOne(@PathVariable String reference, @AuthenticationPrincipal Jwt jwt, Authentication auth) {
        boolean adviser = auth.getAuthorities().stream().anyMatch(a -> "ROLE_CONSEILLER".equals(a.getAuthority()));
        return CreditView.of(service.findVisible(reference, jwt.getSubject(), adviser));
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<CreditView> search(@RequestParam(required = false) LocalDate from,
                                   @RequestParam(required = false) LocalDate to,
                                   @RequestParam(required = false) CreditStatus status) {
        return service.search(from, to, status).stream().map(CreditView::of).toList();
    }

    @PostMapping("/{reference}/decision")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditView decide(@PathVariable String reference, @Valid @RequestBody DecisionRequest body,
                             Authentication auth) {
        return CreditView.of(service.decide(reference, body.decision(), body.reason(), auth.getName()));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditDashboard dashboard(@RequestParam(required = false) LocalDate from,
                                     @RequestParam(required = false) LocalDate to) {
        return service.dashboard(from, to);
    }
}
