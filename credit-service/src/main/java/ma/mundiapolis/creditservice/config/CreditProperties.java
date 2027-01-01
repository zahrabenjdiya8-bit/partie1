package ma.mundiapolis.creditservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.time.Duration;

@ConfigurationProperties("ebank.credit")
public record CreditProperties(
        BigDecimal minAmount,
        BigDecimal maxAmount,
        int minDurationMonths,
        int maxDurationMonths,
        Duration linkCodeValidity) {
}
