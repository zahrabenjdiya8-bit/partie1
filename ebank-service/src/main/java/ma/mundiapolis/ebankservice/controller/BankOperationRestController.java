package ma.mundiapolis.ebankservice.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ma.mundiapolis.ebankservice.domain.BankOperation;
import ma.mundiapolis.ebankservice.domain.OperationType;
import ma.mundiapolis.ebankservice.service.BankOperationService;
import ma.mundiapolis.ebankservice.service.BankOperationService.AccountMonth;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class BankOperationRestController {

    private final BankOperationService operations;

    public BankOperationRestController(BankOperationService operations) {
        this.operations = operations;
    }

    public record OperationRequest(@NotNull OperationType type,
                                   @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal amount,
                                   @NotBlank @Size(max = 200) String label) {}

    @PostMapping("/{accountId}/operations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CONSEILLER')")
    public BankOperation record(@PathVariable String accountId, @Valid @RequestBody OperationRequest body) {
        return operations.record(accountId, body.type(), body.amount(), body.label());
    }

    @GetMapping("/{accountId}/operations")
    @PreAuthorize("hasRole('CONSEILLER') or @accountAccess.owns(authentication, #accountId)")
    public List<BankOperation> findByAccount(@PathVariable String accountId) {
        return operations.findByAccount(accountId);
    }

    /** Source de lecture du job Spring Batch des relevés. */
    @GetMapping("/monthly-activity")
    @PreAuthorize("hasRole('SERVICE')")
    public List<AccountMonth> monthlyActivity(@RequestParam YearMonth month) {
        return operations.monthlyActivity(month);
    }
}
