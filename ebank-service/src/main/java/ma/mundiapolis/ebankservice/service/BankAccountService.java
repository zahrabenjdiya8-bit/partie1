package ma.mundiapolis.ebankservice.service;

import ma.mundiapolis.ebankservice.domain.BankAccount;
import ma.mundiapolis.ebankservice.repository.BankAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class BankAccountService {

    private final BankAccountRepository accountRepository;

    public BankAccountService(BankAccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional(readOnly = true)
    public List<BankAccount> findAll() {
        return accountRepository.findAll();
    }

    @Transactional(readOnly = true)
    public BankAccount findById(String id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new BankAccountNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<BankAccount> findByCustomerId(Long customerId) {
        return accountRepository.findByCustomerId(customerId);
    }

    public BankAccount create(BankAccount account) {
        if (account.getId() == null || account.getId().isBlank()) {
            account.setId(UUID.randomUUID().toString());
        }
        if (account.getCreatedAt() == null) {
            account.setCreatedAt(Instant.now());
        }
        return accountRepository.save(account);
    }
}
