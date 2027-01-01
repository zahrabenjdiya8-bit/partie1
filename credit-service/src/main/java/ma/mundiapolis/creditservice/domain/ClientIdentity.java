package ma.mundiapolis.creditservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;

/** Identité vérifiée d'un client, issue uniquement d'un jeton Keycloak. */
@Embeddable
public record ClientIdentity(
        @Column(name = "owner_sub", nullable = false) String sub,
        @Column(name = "customer_id", nullable = false) Long customerId,
        @Column(name = "customer_name", nullable = false) String name) {

    public static ClientIdentity from(Jwt jwt) {
        Object customerId = jwt.getClaim("customer_id");
        if (!(customerId instanceof Number number)) {
            throw new AccessDeniedException("Ce compte n'est rattaché à aucun client E-Bank.");
        }
        String name = jwt.getClaimAsString("name");
        return new ClientIdentity(jwt.getSubject(), number.longValue(),
                name != null ? name : jwt.getClaimAsString("preferred_username"));
    }
}
