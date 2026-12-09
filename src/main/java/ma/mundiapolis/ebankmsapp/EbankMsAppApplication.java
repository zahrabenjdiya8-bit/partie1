package ma.mundiapolis.ebankmsapp;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import ma.mundiapolis.ebankmsapp.entities.Customer;
import ma.mundiapolis.ebankmsapp.service.CustomerService;

@SpringBootApplication
public class EbankMsAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankMsAppApplication.class, args);
    }

    @Bean
    CommandLineRunner commandLineRunner(CustomerService customerService){
        return args -> {
            var names = java.util.List.of("mohamed", "imane", "yassine");
            names.forEach(name -> {
                Customer customer = new Customer();
                customer.setName(name);
                customer.setEmail(name + "@gmail.com");
                customerService.saveCustomer(customer);
            });
        };
    }



}
