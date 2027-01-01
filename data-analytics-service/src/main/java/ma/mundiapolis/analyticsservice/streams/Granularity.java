package ma.mundiapolis.analyticsservice.streams;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

public enum Granularity {
    DAY, MONTH;

    /** Exemples : 2026-12-30 (jour) ou 2026-12 (mois), dans le fuseau de la banque. */
    public String periodOf(Instant date, ZoneId zone) {
        LocalDate day = date.atZone(zone).toLocalDate();
        return this == DAY ? day.toString() : YearMonth.from(day).toString();
    }
}
