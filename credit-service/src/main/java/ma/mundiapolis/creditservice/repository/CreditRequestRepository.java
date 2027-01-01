package ma.mundiapolis.creditservice.repository;

import ma.mundiapolis.creditservice.domain.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, UUID> {

    Optional<CreditRequest> findByReference(String reference);

    Optional<CreditRequest> findByIdempotencyKey(String idempotencyKey);

    List<CreditRequest> findByOwnerSubOrderByCreatedAtDesc(String ownerSub);

    /** Demandes déposées dans [from, to[. */
    @Query("select c from CreditRequest c where c.createdAt >= :from and c.createdAt < :to order by c.createdAt desc")
    List<CreditRequest> findDepositedBetween(Instant from, Instant to);
}
