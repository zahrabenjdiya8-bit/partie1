package ma.mundiapolis.analyticsservice.streams;

import java.math.BigDecimal;

public record PeriodStats(String accountId, Granularity granularity, String period, long operations,
                          BigDecimal totalDebits, BigDecimal totalCredits) {

    static PeriodStats empty() {
        return new PeriodStats(null, null, null, 0, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    /** @param key compte|granularité|période */
    PeriodStats add(String key, OperationEvent event) {
        String[] parts = key.split("\\|");
        boolean debit = event.type() == OperationEvent.Type.DEBIT;
        return new PeriodStats(parts[0], Granularity.valueOf(parts[1]), parts[2], operations + 1,
                debit ? totalDebits.add(event.amount()) : totalDebits,
                debit ? totalCredits : totalCredits.add(event.amount()));
    }
}
