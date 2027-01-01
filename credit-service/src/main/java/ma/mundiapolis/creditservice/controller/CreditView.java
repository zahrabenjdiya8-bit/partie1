package ma.mundiapolis.creditservice.controller;

import ma.mundiapolis.creditservice.domain.Channel;
import ma.mundiapolis.creditservice.domain.CreditRequest;
import ma.mundiapolis.creditservice.domain.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditView(String reference, Long customerId, String customerName, BigDecimal amount, int durationMonths,
                         Channel channel, CreditStatus status, String statusLabel, Instant createdAt,
                         Instant decidedAt, String decisionReason) {

    public static CreditView of(CreditRequest r) {
        return new CreditView(r.getReference(), r.getCustomerId(), r.getCustomerName(), r.getAmount(),
                r.getDurationMonths(), r.getChannel(), r.getStatus(), r.getStatus().label(), r.getCreatedAt(),
                r.getDecidedAt(), r.getDecisionReason());
    }
}
