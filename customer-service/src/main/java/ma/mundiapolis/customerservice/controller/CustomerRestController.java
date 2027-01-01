package ma.mundiapolis.customerservice.controller;

import jakarta.validation.Valid;
import ma.mundiapolis.customerservice.domain.Customer;
import ma.mundiapolis.customerservice.service.CustomerOverview;
import ma.mundiapolis.customerservice.service.CustomerService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerRestController {

    private final CustomerService customerService;

    public CustomerRestController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<Customer> findAll() {
        return customerService.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('CONSEILLER') or @customerAccess.owns(authentication, #id)")
    public Customer findById(@PathVariable Long id) {
        return customerService.findById(id);
    }

    @GetMapping("/{id}/overview")
    @PreAuthorize("hasRole('CONSEILLER') or @customerAccess.owns(authentication, #id)")
    public CustomerOverview findOverview(@PathVariable Long id) {
        return customerService.findOverview(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    @ResponseStatus(HttpStatus.CREATED)
    public Customer create(@Valid @RequestBody Customer customer) {
        return customerService.create(customer);
    }
}
