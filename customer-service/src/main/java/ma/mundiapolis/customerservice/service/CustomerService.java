package ma.mundiapolis.customerservice.service;

import ma.mundiapolis.customerservice.client.BankAccountDto;
import ma.mundiapolis.customerservice.domain.Customer;
import ma.mundiapolis.customerservice.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final BankAccountLookupService bankAccountLookupService;

    public CustomerService(CustomerRepository customerRepository, BankAccountLookupService bankAccountLookupService) {
        this.customerRepository = customerRepository;
        this.bankAccountLookupService = bankAccountLookupService;
    }

    @Transactional(readOnly = true)
    public List<Customer> findAll() {
        return customerRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Customer findById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    public Customer create(Customer customer) {
        if (customerRepository.existsByEmail(customer.getEmail())) {
            throw new DuplicateCustomerEmailException(customer.getEmail());
        }
        return customerRepository.save(customer);
    }

    @Transactional(readOnly = true)
    public CustomerOverview findOverview(Long id) {
        Customer customer = findById(id);
        BankAccountLookup lookup = bankAccountLookupService.findForCustomer(id);
        return new CustomerOverview(customer, lookup.accounts(), lookup.available(), lookup.message());
    }
}
