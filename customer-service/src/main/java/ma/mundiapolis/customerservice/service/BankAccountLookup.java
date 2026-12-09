package ma.mundiapolis.customerservice.service;

import ma.mundiapolis.customerservice.client.BankAccountDto;

import java.util.List;

public record BankAccountLookup(List<BankAccountDto> accounts, boolean available, String message) {
    public BankAccountLookup {
        accounts = List.copyOf(accounts);
    }
}
