package ma.mundiapolis.ebankservice;

import ma.mundiapolis.ebankservice.domain.BankAccount;
import ma.mundiapolis.ebankservice.repository.BankAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;

@SpringBootApplication
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner seedAccounts(BankAccountRepository accounts) {
        return args -> {
            if (accounts.count() == 0) {
                accounts.saveAll(java.util.List.of(
                        new BankAccount(1L, "CURRENT", new BigDecimal("15000.00")),
                        new BankAccount(1L, "SAVINGS", new BigDecimal("28000.00")),
                        new BankAccount(2L, "CURRENT", new BigDecimal("9700.00")),
                        new BankAccount(3L, "SAVINGS", new BigDecimal("41000.00"))
                ));
            }
        };
    }
}
