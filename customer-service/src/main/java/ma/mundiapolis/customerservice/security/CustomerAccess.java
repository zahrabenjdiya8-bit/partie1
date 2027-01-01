package ma.mundiapolis.customerservice.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Utilisé dans les expressions {@code @PreAuthorize} : le dossier demandé est-il celui du client connecté ? */
@Component("customerAccess")
public class CustomerAccess {

    public boolean owns(Authentication authentication, Long customerId) {
        return authentication.getPrincipal() instanceof Jwt jwt
                && jwt.getClaim("customer_id") instanceof Number own
                && own.longValue() == customerId;
    }
}
