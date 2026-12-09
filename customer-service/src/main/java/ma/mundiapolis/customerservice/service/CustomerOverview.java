package ma.mundiapolis.customerservice.service;

import ma.mundiapolis.customerservice.client.BankAccountDto;
import ma.mundiapolis.customerservice.domain.Customer;

import java.util.List;

public record CustomerOverview(
        Customer customer,
        List<BankAccountDto> bankAccounts,
        boolean bankServiceAvailable,
        String bankServiceMessage) {
}
