package ma.mundiapolis.creditservice.service;

import ma.mundiapolis.creditservice.config.CreditProperties;
import ma.mundiapolis.creditservice.domain.*;
import ma.mundiapolis.creditservice.repository.CreditRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.OptionalDouble;

/** Règles communes aux deux canaux de dépôt (Angular et Telegram). */
@Service
public class CreditRequestService {

    private static final Instant MAX_INSTANT = Instant.parse("9999-01-01T00:00:00Z");

    private final CreditRequestRepository requests;
    private final CreditProperties rules;
    private final ZoneId zone;

    public CreditRequestService(CreditRequestRepository requests, CreditProperties rules,
                                @Value("${ebank.zone}") ZoneId zone) {
        this.requests = requests;
        this.rules = rules;
        this.zone = zone;
    }

    @Transactional
    public CreditRequest submit(ClientIdentity owner, BigDecimal amount, Integer durationMonths,
                                Channel channel, String idempotencyKey) {
        validate(amount, durationMonths);
        if (idempotencyKey != null) {
            var existing = requests.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                if (!existing.get().getOwnerSub().equals(owner.sub())) {
                    throw new BusinessException(HttpStatus.CONFLICT, "Clé de dépôt déjà utilisée.");
                }
                return existing.get();
            }
        }
        Instant now = Instant.now();
        String reference = "CR-" + now.atZone(zone).getYear() + "-" + RandomCodes.next(8);
        return requests.save(new CreditRequest(reference, owner, amount, durationMonths, channel, idempotencyKey, now));
    }

    private void validate(BigDecimal amount, Integer durationMonths) {
        if (amount == null || amount.compareTo(rules.minAmount()) < 0 || amount.compareTo(rules.maxAmount()) > 0
                || amount.stripTrailingZeros().scale() > 2) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Le montant doit être compris entre "
                    + rules.minAmount().toPlainString() + " et " + rules.maxAmount().toPlainString()
                    + " MAD, avec deux décimales au maximum.");
        }
        if (durationMonths == null || durationMonths < rules.minDurationMonths()
                || durationMonths > rules.maxDurationMonths()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "La durée doit être comprise entre "
                    + rules.minDurationMonths() + " et " + rules.maxDurationMonths() + " mois.");
        }
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> findMine(String ownerSub) {
        return requests.findByOwnerSubOrderByCreatedAtDesc(ownerSub);
    }

    /** Un client n'accède qu'à ses propres demandes ; un conseiller accède à toutes. */
    @Transactional(readOnly = true)
    public CreditRequest findVisible(String reference, String requesterSub, boolean adviser) {
        CreditRequest request = findByReference(reference);
        if (!adviser && !request.getOwnerSub().equals(requesterSub)) {
            throw new AccessDeniedException("Cette demande appartient à un autre client.");
        }
        return request;
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> search(LocalDate from, LocalDate to, CreditStatus status) {
        return deposited(from, to).stream().filter(r -> status == null || r.getStatus() == status).toList();
    }

    @Transactional
    public CreditRequest decide(String reference, CreditStatus decision, String reason, String adviser) {
        if (decision != CreditStatus.ACCEPTEE && decision != CreditStatus.REFUSEE) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "La décision doit être ACCEPTEE ou REFUSEE.");
        }
        CreditRequest request = findByReference(reference);
        if (!request.isPending()) {
            throw new BusinessException(HttpStatus.CONFLICT, "Cette demande a déjà été traitée : sa décision est définitive.");
        }
        request.decide(decision, reason.strip(), adviser, Instant.now());
        return requests.saveAndFlush(request);
    }

    @Transactional(readOnly = true)
    public CreditDashboard dashboard(LocalDate from, LocalDate to) {
        List<CreditRequest> list = deposited(from, to);
        OptionalDouble average = list.stream().filter(r -> r.getDecidedAt() != null)
                .mapToLong(r -> Duration.between(r.getCreatedAt(), r.getDecidedAt()).toSeconds()).average();
        return new CreditDashboard(list.size(),
                count(list, CreditStatus.EN_ATTENTE), count(list, CreditStatus.ACCEPTEE), count(list, CreditStatus.REFUSEE),
                list.stream().filter(r -> r.getChannel() == Channel.ANGULAR).count(),
                list.stream().filter(r -> r.getChannel() == Channel.TELEGRAM).count(),
                average.isPresent() ? Math.round(average.getAsDouble()) : null);
    }

    private static long count(List<CreditRequest> list, CreditStatus status) {
        return list.stream().filter(r -> r.getStatus() == status).count();
    }

    /** Filtre sur la date de dépôt, bornes incluses, dans le fuseau de la banque. */
    private List<CreditRequest> deposited(LocalDate from, LocalDate to) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "La date de fin précède la date de début.");
        }
        return requests.findDepositedBetween(
                from == null ? Instant.EPOCH : from.atStartOfDay(zone).toInstant(),
                to == null ? MAX_INSTANT : to.plusDays(1).atStartOfDay(zone).toInstant());
    }

    private CreditRequest findByReference(String reference) {
        return requests.findByReference(reference).orElseThrow(() ->
                new BusinessException(HttpStatus.NOT_FOUND, "Demande introuvable : " + reference));
    }
}
