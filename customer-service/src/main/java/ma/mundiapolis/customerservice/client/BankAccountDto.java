package ma.mundiapolis.customerservice.client;

import java.math.BigDecimal;
import java.time.Instant;

public record BankAccountDto(String id, Instant createdAt, BigDecimal balance, String type, Long customerId) {
}
