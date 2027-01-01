package ma.mundiapolis.ebankservice;

import ma.mundiapolis.ebankservice.domain.OperationType;
import ma.mundiapolis.ebankservice.repository.BankOperationRepository;
import ma.mundiapolis.ebankservice.service.BankAccountService;
import ma.mundiapolis.ebankservice.service.BankOperationService;
import ma.mundiapolis.ebankservice.service.InsufficientBalanceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BankOperationTests {

    @Autowired MockMvc mvc;
    @Autowired BankOperationService service;
    @Autowired BankAccountService accounts;
    @Autowired BankOperationRepository operations;

    private static RequestPostProcessor user(String role, Long customerId) {
        return jwt().jwt(j -> { j.subject("s"); if (customerId != null) j.claim("customer_id", customerId); })
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void operationUpdatesBalanceAndRejectsOverdraft() {
        var account = accounts.findByCustomerId(3L).getFirst();
        service.record(account.getId(), OperationType.DEBIT, new BigDecimal("1000.00"), "Retrait");
        assertThat(accounts.findById(account.getId()).getBalance()).isEqualByComparingTo("40000.00");
        long before = operations.count();
        assertThatThrownBy(() -> service.record(account.getId(), OperationType.DEBIT, new BigDecimal("99999"), "Trop"))
                .isInstanceOf(InsufficientBalanceException.class);
        assertThat(operations.count()).isEqualTo(before);
    }

    @Test
    void monthlyActivityRebuildsConsistentOpeningBalances() {
        YearMonth last = YearMonth.now(ZoneId.of("Africa/Casablanca")).minusMonths(1);
        var previous = service.monthlyActivity(last.minusMonths(1));
        var current = service.monthlyActivity(last);
        assertThat(current).hasSize(2);
        for (var month : current) {
            var before = previous.stream().filter(p -> p.accountId().equals(month.accountId())).findFirst().orElseThrow();
            BigDecimal closing = before.operations().stream().map(o -> o.signedAmount())
                    .reduce(before.openingBalance(), BigDecimal::add);
            assertThat(month.openingBalance()).isEqualByComparingTo(closing);
        }
        assertThat(service.monthlyActivity(YearMonth.of(2000, 1))).isEmpty();
    }

    @Test
    void accountsAreProtected() throws Exception {
        String id = accounts.findByCustomerId(1L).getFirst().getId();
        mvc.perform(get("/api/accounts/{id}", id)).andExpect(status().isUnauthorized());
        for (String path : new String[]{"/api/accounts/" + id, "/api/accounts/" + id + "/operations", "/api/accounts/customer/1"}) {
            mvc.perform(get(path).with(user("CLIENT", 1L))).andExpect(status().isOk());
            mvc.perform(get(path).with(user("CLIENT", 2L))).andExpect(status().isForbidden());
            mvc.perform(get(path).with(user("CONSEILLER", null))).andExpect(status().isOk());
        }
        mvc.perform(get("/api/accounts").with(user("CLIENT", 1L))).andExpect(status().isForbidden());
        mvc.perform(get("/api/accounts/monthly-activity?month=2026-01").with(user("CONSEILLER", null)))
                .andExpect(status().isForbidden());
    }
}
