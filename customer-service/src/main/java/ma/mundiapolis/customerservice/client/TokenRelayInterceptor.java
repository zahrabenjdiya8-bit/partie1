package ma.mundiapolis.customerservice.client;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/** Relaie le jeton de l'utilisateur pour que ebank-service applique aussi ses propres droits. */
@Component
public class TokenRelayInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            template.header("Authorization", "Bearer " + token.getToken().getTokenValue());
        }
    }
}
