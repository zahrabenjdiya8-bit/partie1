package ma.mundiapolis.creditservice.controller;

import ma.mundiapolis.creditservice.domain.ClientIdentity;
import ma.mundiapolis.creditservice.service.TelegramLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/** Association du compte Telegram, à l'initiative du client connecté dans Angular. */
@RestController
@RequestMapping("/api/credits/telegram")
@PreAuthorize("hasRole('CLIENT')")
public class TelegramLinkRestController {

    private final TelegramLinkService service;

    public TelegramLinkRestController(TelegramLinkService service) {
        this.service = service;
    }

    public record LinkCode(String code, Instant expiresAt) {}

    public record LinkStatus(boolean linked, Instant linkedAt) {}

    @PostMapping("/code")
    @ResponseStatus(HttpStatus.CREATED)
    public LinkCode createCode(@AuthenticationPrincipal Jwt jwt) {
        var code = service.createCode(ClientIdentity.from(jwt));
        return new LinkCode(code.getCode(), code.getExpiresAt());
    }

    @GetMapping
    public LinkStatus status(@AuthenticationPrincipal Jwt jwt) {
        return service.findByOwner(jwt.getSubject())
                .map(l -> new LinkStatus(true, l.getLinkedAt())).orElse(new LinkStatus(false, null));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@AuthenticationPrincipal Jwt jwt) {
        service.unlink(jwt.getSubject());
    }
}
