package ma.mundiapolis.customerservice.service;

import ma.mundiapolis.customerservice.client.BankAccountClient;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.stereotype.Service;

import java.util.List;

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
        return circuitBreaker.run(
                () -> new BankAccountLookup(bankAccountClient.findByCustomerId(customerId), true, "OK"),
                cause -> new BankAccountLookup(List.of(), false,
                        "Le service bancaire est temporairement indisponible."));
    }
}
