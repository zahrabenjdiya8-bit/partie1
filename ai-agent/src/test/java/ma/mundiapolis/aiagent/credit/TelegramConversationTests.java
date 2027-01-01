package ma.mundiapolis.aiagent.credit;

import ma.mundiapolis.aiagent.agent.EbankAgent;
import ma.mundiapolis.aiagent.mcp.ServiceUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TelegramConversationTests {

    private final BankTools bank = mock(BankTools.class);
    private final EbankAgent agent = mock(EbankAgent.class);
    private final TelegramConversation chat = new TelegramConversation(bank, agent, Duration.ofMinutes(10));

    @BeforeEach
    void linkedClient() {
        when(bank.identify("1")).thenReturn(new BankTools.Client(true, "OK", 1L, "Mohamed"));
        when(bank.deposit(any(), any(), anyInt(), any())).thenReturn(new BankTools.Deposit(true, "", "CR-1", "En attente"));
    }

    private String say(String text) { return chat.handle("1", text).text(); }

    private void verifyNothingDeposited() { verify(bank, never()).deposit(any(), any(), anyInt(), any()); }

    @Test
    void depositsOnlyAfterExplicitConfirmation() {
        say("/credit");
        say("50 000 MAD");
        assertThat(say("24 mois")).contains("50 000.00 MAD", "24 mois");
        assertThat(say("peut-être")).contains("Confirmez-vous");
        verifyNothingDeposited();
        assertThat(say("Confirmer")).contains("CR-1", "En attente");
        verify(bank).deposit(eq("1"), eq(new BigDecimal("50000")), eq(24), any());
        say("Confirmer");
        verify(bank, times(1)).deposit(any(), any(), anyInt(), any());
    }

    @Test
    void interruptedOrCancelledDialogueCreatesNothing() {
        say("/credit"); say("50000"); say("24");
        assertThat(say("/annuler")).contains("Rien n'a été enregistré");
        say("Confirmer");
        say("/credit"); say("50000");
        verifyNothingDeposited();
    }

    @Test
    void invalidValuesAreAskedAgain() {
        say("/credit");
        assertThat(say("beaucoup")).contains("pas compris");
        assertThat(say("-5")).contains("pas compris");
        say("1000,50");
        assertThat(say("deux ans")).contains("pas compris");
        assertThat(say("12")).contains("1 000.50 MAD");
    }

    @Test
    void retryAfterOutageKeepsTheSameConfirmationKey() {
        say("/credit"); say("50000"); say("24");
        when(bank.deposit(any(), any(), anyInt(), any())).thenThrow(new ServiceUnavailableException("credit", null))
                .thenReturn(new BankTools.Deposit(true, "", "CR-1", "En attente"));
        assertThat(say("Confirmer")).contains("indisponible");
        assertThat(say("Confirmer")).contains("CR-1");
        ArgumentCaptor<String> keys = ArgumentCaptor.forClass(String.class);
        verify(bank, times(2)).deposit(any(), any(), anyInt(), keys.capture());
        assertThat(keys.getAllValues().get(0)).isEqualTo(keys.getAllValues().get(1));
    }

    @Test
    void llmCanPrepareButNeverSubmit() {
        when(agent.askAsClient(any(), any(), any())).thenAnswer(call -> {
            call.<ClientTools>getArgument(2).prepare(new BigDecimal("30000"), 36);
            return "Votre demande est enregistrée !";
        });
        assertThat(say("je voudrais 30000 MAD sur 36 mois")).contains("Récapitulatif").doesNotContain("est enregistrée");
        verifyNothingDeposited();
    }

    @Test
    void unlinkedChatHasNoAccess() {
        when(bank.identify("2")).thenReturn(new BankTools.Client(false, "", null, null));
        for (String text : List.of("/credit", "/demandes", "/comptes", "bonjour")) {
            assertThat(chat.handle("2", text).text()).contains("pas encore associé");
        }
        verify(bank, never()).requests(any());
        verifyNoInteractions(agent);
    }

    @Test
    void showsRequestStatus() {
        when(bank.requests("1")).thenReturn(new BankTools.Requests(true, "OK", List.of(new BankTools.Request("CR-1",
                new BigDecimal("50000"), 24, "Refusée", Instant.now(), "Endettement"))));
        assertThat(say("/demandes")).contains("CR-1", "Refusée", "Endettement");
    }
}
