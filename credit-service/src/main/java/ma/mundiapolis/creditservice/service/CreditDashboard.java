package ma.mundiapolis.creditservice.service;

/** averageDecisionSeconds vaut null tant qu'aucune demande de la période n'est traitée. */
public record CreditDashboard(long total, long pending, long accepted, long refused,
                              long fromAngular, long fromTelegram, Long averageDecisionSeconds) {
}
