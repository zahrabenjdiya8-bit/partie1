package ma.mundiapolis.creditservice;

import ma.mundiapolis.creditservice.mcp.CreditMcpTools;
import ma.mundiapolis.creditservice.repository.CreditRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CreditApiTests {

    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired CreditRequestRepository requests;
    @Autowired CreditMcpTools tools;

    private final RequestPostProcessor mohamed = client("mohamed", 1);
    private final RequestPostProcessor imane = client("imane", 2);
    private final RequestPostProcessor adviser = jwt().jwt(j -> j.subject("adviser").claim("preferred_username", "conseiller"))
            .authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"));

    private static RequestPostProcessor client(String name, long customerId) {
        return jwt().jwt(j -> j.subject("sub-" + name).claim("customer_id", customerId).claim("name", name))
                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    @BeforeEach
    void clean() { requests.deleteAll(); }

    private String deposit(RequestPostProcessor who) throws Exception {
        String body = mvc.perform(post("/api/credits").with(who).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":50000,\"durationMonths\":24}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusLabel").value("En attente"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("reference").asString();
    }

    private void decide(String reference, String decision, String reason, int expected) throws Exception {
        mvc.perform(post("/api/credits/{r}/decision", reference).with(adviser).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("decision", decision, "reason", reason))))
                .andExpect(status().is(expected));
    }

    private void linkTelegram(RequestPostProcessor who, String chatId) throws Exception {
        String body = mvc.perform(post("/api/credits/telegram/code").with(who)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String code = json.readTree(body).get("code").asString();
        assertThat(tools.link(code, chatId).ok()).isTrue();
        assertThat(tools.link(code, "other-chat").ok()).as("code à usage unique").isFalse();
    }

    @Test
    void clientOnlySeesOwnRequests() throws Exception {
        String reference = deposit(mohamed);
        mvc.perform(get("/api/credits/{r}", reference).with(mohamed)).andExpect(status().isOk());
        mvc.perform(get("/api/credits/{r}", reference).with(imane)).andExpect(status().isForbidden());
        mvc.perform(get("/api/credits/mine").with(imane)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/credits/{r}", reference)).andExpect(status().isUnauthorized());
    }

    @Test
    void adviserEndpointsAreForbiddenToClientsAndConversely() throws Exception {
        String reference = deposit(mohamed);
        mvc.perform(get("/api/credits").with(mohamed)).andExpect(status().isForbidden());
        mvc.perform(get("/api/credits/dashboard").with(mohamed)).andExpect(status().isForbidden());
        mvc.perform(post("/api/credits/{r}/decision", reference).with(mohamed).contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"ACCEPTEE\",\"reason\":\"moi\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/credits").with(adviser).contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":50000,\"durationMonths\":24}")).andExpect(status().isForbidden());
        mvc.perform(post("/mcp").with(mohamed).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void decisionNeedsReasonAndIsFinal() throws Exception {
        String reference = deposit(mohamed);
        decide(reference, "ACCEPTEE", " ", 400);
        decide(reference, "EN_ATTENTE", "motif", 400);
        decide(reference, "ACCEPTEE", "Dossier solide", 200);
        decide(reference, "REFUSEE", "Changement d'avis", 409);
        mvc.perform(get("/api/credits/{r}", reference).with(mohamed))
                .andExpect(jsonPath("$.status").value("ACCEPTEE"))
                .andExpect(jsonPath("$.decisionReason").value("Dossier solide"));
    }

    @Test
    void invalidAmountsAndDurationsAreRejectedOnBothChannels() throws Exception {
        for (String body : new String[]{"{\"amount\":-5,\"durationMonths\":24}", "{\"amount\":50000,\"durationMonths\":1}",
                "{\"amount\":50000.123,\"durationMonths\":24}", "{\"durationMonths\":24}"}) {
            mvc.perform(post("/api/credits").with(mohamed).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        linkTelegram(mohamed, "chat-1");
        assertThat(tools.submit("chat-1", new BigDecimal("5"), 24, "k").ok()).isFalse();
        assertThat(requests.count()).isZero();
    }

    @Test
    void telegramDepositBelongsToLinkedClientAndIsIdempotent() throws Exception {
        assertThat(tools.submit("inconnu", new BigDecimal("20000"), 12, "k0").ok()).isFalse();
        linkTelegram(mohamed, "chat-1");
        var first = tools.submit("chat-1", new BigDecimal("20000"), 12, "k1");
        var replay = tools.submit("chat-1", new BigDecimal("20000"), 12, "k1");
        assertThat(first.ok()).isTrue();
        assertThat(replay.reference()).isEqualTo(first.reference());
        assertThat(requests.count()).isEqualTo(1);
        mvc.perform(get("/api/credits/mine").with(mohamed))
                .andExpect(jsonPath("$[0].reference").value(first.reference()))
                .andExpect(jsonPath("$[0].channel").value("TELEGRAM"));
        assertThat(tools.list("chat-1").demandes()).hasSize(1);
        linkTelegram(imane, "chat-2");
        assertThat(tools.list("chat-2").demandes()).isEmpty();
        assertThat(tools.submit("chat-2", new BigDecimal("20000"), 12, "k1").ok()).isFalse();
    }

    @Test
    void dashboardCountsBothChannelsAndFiltersOnDepositDate() throws Exception {
        linkTelegram(mohamed, "chat-1");
        String angular = deposit(mohamed);
        tools.submit("chat-1", new BigDecimal("20000"), 12, "k9");
        mvc.perform(get("/api/credits/dashboard").with(adviser))
                .andExpect(jsonPath("$.averageDecisionSeconds").isEmpty());
        decide(angular, "REFUSEE", "Endettement", 200);
        mvc.perform(get("/api/credits/dashboard").with(adviser))
                .andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.pending").value(1))
                .andExpect(jsonPath("$.refused").value(1)).andExpect(jsonPath("$.fromTelegram").value(1))
                .andExpect(jsonPath("$.averageDecisionSeconds").isNumber());
        mvc.perform(get("/api/credits/dashboard").param("to", "2020-01-01").with(adviser))
                .andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/credits/dashboard").param("from", "2026-02-01").param("to", "2026-01-01").with(adviser))
                .andExpect(status().isBadRequest());
    }
}
