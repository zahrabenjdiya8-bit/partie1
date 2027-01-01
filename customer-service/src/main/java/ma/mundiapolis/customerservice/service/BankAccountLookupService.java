package ma.mundiapolis.customerservice.service;

import ma.mundiapolis.customerservice.client.BankAccountClient;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Supplier;

@Service
public class BankAccountLookupService {

    private final BankAccountClient bankAccountClient;
    private final org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public BankAccountLookupService(
            BankAccountClient bankAccountClient,
            org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.bankAccountClient = bankAccountClient;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    public BankAccountLookup findForCustomer(Long customerId) {
        CircuitBreaker circuitBreaker = circuitBreakerFactory.create("ebankService");
        // Le disjoncteur peut changer de thread : l'identité est transmise pour que Feign relaie le jeton
        Supplier<BankAccountLookup> call = withCurrentUser(
                () -> new BankAccountLookup(bankAccountClient.findByCustomerId(customerId), true, "OK"));
        return circuitBreaker.run(call,
                cause -> new BankAccountLookup(List.of(), false,
                        "Le service bancaire est temporairement indisponible."));
    }

    private static <T> Supplier<T> withCurrentUser(Supplier<T> call) {
        SecurityContext caller = SecurityContextHolder.getContext();
        return () -> {
            SecurityContext previous = SecurityContextHolder.getContext();
            SecurityContextHolder.setContext(caller);
            try {
                return call.get();
            } finally {
                SecurityContextHolder.setContext(previous);
            }
        };
    }
}
