package ma.mundiapolis.customerservice;

import ma.mundiapolis.customerservice.client.BankAccountClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerOverviewTests {

    @Autowired MockMvc mvc;
    @MockitoBean BankAccountClient bankAccounts;

    private static RequestPostProcessor client(long customerId) {
        return jwt().jwt(j -> j.subject("s").claim("customer_id", customerId))
                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    @Test
    void callerIdentityReachesTheFeignCallThroughTheCircuitBreaker() throws Exception {
        when(bankAccounts.findByCustomerId(any())).thenAnswer(call -> {
            if (SecurityContextHolder.getContext().getAuthentication() == null) throw new IllegalStateException("sans jeton");
            return List.of();
        });
        mvc.perform(get("/api/customers/1/overview").with(client(1)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.bankServiceAvailable").value(true));
    }

    @Test
    void clientsCannotReadOtherCustomers() throws Exception {
        mvc.perform(get("/api/customers/1").with(client(2))).andExpect(status().isForbidden());
        mvc.perform(get("/api/customers").with(client(1))).andExpect(status().isForbidden());
    }
}
