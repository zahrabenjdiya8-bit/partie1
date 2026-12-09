package ma.mundiapolis.customerservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "ebank-service", path = "/api/accounts")
public interface BankAccountClient {

    @GetMapping("/customer/{customerId}")
    List<BankAccountDto> findByCustomerId(@PathVariable("customerId") Long customerId);
}
