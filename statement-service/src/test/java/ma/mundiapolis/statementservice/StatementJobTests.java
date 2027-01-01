package ma.mundiapolis.statementservice;

import ma.mundiapolis.statementservice.client.AccountMonth;
import ma.mundiapolis.statementservice.client.AccountMonth.Operation;
import ma.mundiapolis.statementservice.client.AccountMonth.OperationType;
import ma.mundiapolis.statementservice.client.EbankClient;
import ma.mundiapolis.statementservice.domain.Statement;
import ma.mundiapolis.statementservice.domain.StatementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class StatementJobTests {

    @Autowired MockMvc mvc;
    @Autowired StatementRepository statements;
    @MockitoBean EbankClient ebank;

    private static RequestPostProcessor user(String role, Long customerId) {
        return jwt().jwt(j -> { j.subject("s"); if (customerId != null) j.claim("customer_id", customerId); })
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void generatesOnceComputesTotalsAndProtectsDownloads() throws Exception {
        when(ebank.monthlyActivity(YearMonth.of(2026, 1))).thenReturn(List.of(new AccountMonth("account-0001", 1L, "CURRENT",
                new BigDecimal("1000.00"), List.of(
                new Operation(Instant.parse("2026-01-02T10:00:00Z"), "Salaire", OperationType.CREDIT, new BigDecimal("500.25")),
                new Operation(Instant.parse("2026-01-03T10:00:00Z"), "Loyer", OperationType.DEBIT, new BigDecimal("300.10"))))));

        mvc.perform(post("/api/statements/generate?month=2026-01").with(user("CLIENT", 1L))).andExpect(status().isForbidden());
        mvc.perform(post("/api/statements/generate?month=2026-01").with(user("CONSEILLER", null)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
        mvc.perform(post("/api/statements/generate?month=2026-01").with(user("CONSEILLER", null)))
                .andExpect(jsonPath("$.created").value(0)).andExpect(jsonPath("$.alreadyExisting").value(1));

        assertThat(statements.findAll()).singleElement().satisfies(s -> {
            assertThat(s.getTotalDebits()).isEqualByComparingTo("300.10");
            assertThat(s.getTotalCredits()).isEqualByComparingTo("500.25");
            assertThat(s.getClosingBalance()).isEqualByComparingTo("1200.15");
        });
        Statement saved = statements.findAll().getFirst();
        assertThatThrownBy(() -> statements.saveAndFlush(new Statement(saved.getAccountId(), saved.getMonth(), 1L, "CURRENT",
                BigDecimal.ZERO, List.of(), Instant.now()))).isInstanceOf(DataIntegrityViolationException.class);

        mvc.perform(get("/api/statements/mine").with(user("CLIENT", 2L))).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/statements/{id}/pdf", saved.getId()).with(user("CLIENT", 2L))).andExpect(status().isForbidden());
        byte[] pdf = mvc.perform(get("/api/statements/{id}/pdf", saved.getId()).with(user("CLIENT", 1L)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");

        mvc.perform(post("/api/statements/generate?month=" + YearMonth.now()).with(user("CONSEILLER", null)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void failedJobIsReported() throws Exception {
        when(ebank.monthlyActivity(YearMonth.of(2026, 2))).thenThrow(new IllegalStateException("arrêté"));
        mvc.perform(post("/api/statements/generate?month=2026-02").with(user("CONSEILLER", null)))
                .andExpect(status().isServiceUnavailable());
    }
}
