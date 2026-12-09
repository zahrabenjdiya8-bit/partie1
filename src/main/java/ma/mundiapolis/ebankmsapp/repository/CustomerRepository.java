package ma.mundiapolis.ebankmsapp.repository;

import ma.mundiapolis.ebankmsapp.entities.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
}
