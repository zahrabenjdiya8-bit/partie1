package ma.mundiapolis.statementservice.client;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.YearMonth;
import java.util.List;

/** Lit les opérations du mois auprès de ebank-service avec le compte technique du service. */
@Component
public class EbankClient {

    private final LoadBalancerClient loadBalancer;
    private final AuthorizedClientServiceOAuth2AuthorizedClientManager tokens;
    private final RestClient rest;

    public EbankClient(LoadBalancerClient loadBalancer, ClientRegistrationRepository registrations,
                       OAuth2AuthorizedClientService clients) {
        this.loadBalancer = loadBalancer;
        this.tokens = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.rest = RestClient.builder().requestFactory(factory).build();
    }

    public List<AccountMonth> monthlyActivity(YearMonth month) {
        ServiceInstance ebank = loadBalancer.choose("ebank-service");
        if (ebank == null) throw new IllegalStateException("ebank-service est indisponible");
        var authorized = tokens.authorize(OAuth2AuthorizeRequest
                .withClientRegistrationId("ebank").principal("statement-service").build());
        if (authorized == null) throw new IllegalStateException("Jeton de service refusé par Keycloak");
        return rest.get()
                .uri(ebank.getUri() + "/api/accounts/monthly-activity?month={month}", month)
                .headers(h -> h.setBearerAuth(authorized.getAccessToken().getTokenValue()))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }
}
