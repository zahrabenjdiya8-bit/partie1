package ma.mundiapolis.customerservice;

import ma.mundiapolis.customerservice.domain.Customer;
import ma.mundiapolis.customerservice.repository.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableFeignClients
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner seedCustomers(CustomerRepository customers) {
        return args -> {
            if (customers.count() == 0) {
                customers.saveAll(java.util.List.of(
                        new Customer("Mohamed", "mohamed@example.com"),
                        new Customer("Imane", "imane@example.com"),
                        new Customer("Yassine", "yassine@example.com")
                ));
            }
        };
    }
}
