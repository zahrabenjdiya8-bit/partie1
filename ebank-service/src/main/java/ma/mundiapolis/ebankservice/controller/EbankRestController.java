package ma.mundiapolis.ebankservice.controller;

import jakarta.validation.Valid;
import ma.mundiapolis.ebankservice.domain.BankAccount;
import ma.mundiapolis.ebankservice.service.BankAccountService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PostAuthorize;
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
@RequestMapping("/api/accounts")
public class EbankRestController {

    private final BankAccountService accountService;

    public EbankRestController(BankAccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<BankAccount> findAll() {
        return accountService.findAll();
    }

    @GetMapping("/{id}")
    @PostAuthorize("hasRole('CONSEILLER') or @customerAccess.owns(authentication, returnObject.customerId)")
    public BankAccount findById(@PathVariable String id) {
        return accountService.findById(id);
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasRole('CONSEILLER') or @customerAccess.owns(authentication, #customerId)")
    public List<BankAccount> findByCustomerId(@PathVariable Long customerId) {
        return accountService.findByCustomerId(customerId);
    }

    @PostMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    @ResponseStatus(HttpStatus.CREATED)
    public BankAccount create(@Valid @RequestBody BankAccount account) {
        return accountService.create(account);
    }
}
