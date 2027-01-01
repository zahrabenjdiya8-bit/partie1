package ma.mundiapolis.ebankservice.security;

import ma.mundiapolis.ebankservice.service.BankAccountService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("accountAccess")
public class AccountAccess {

    private final BankAccountService accounts;
    private final CustomerAccess customerAccess;

    public AccountAccess(BankAccountService accounts, CustomerAccess customerAccess) {
        this.accounts = accounts;
        this.customerAccess = customerAccess;
    }

    public boolean owns(Authentication authentication, String accountId) {
        return customerAccess.owns(authentication, accounts.findById(accountId).getCustomerId());
    }
}
