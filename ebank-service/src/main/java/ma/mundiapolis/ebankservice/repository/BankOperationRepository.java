package ma.mundiapolis.ebankservice.repository;

import ma.mundiapolis.ebankservice.domain.BankOperation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BankOperationRepository extends JpaRepository<BankOperation, UUID> {

    List<BankOperation> findByAccountIdOrderByDateDesc(String accountId);

    @Query("select o from BankOperation o where o.accountId = :accountId and o.date >= :from order by o.date, o.id")
    List<BankOperation> findSince(String accountId, Instant from);

    @Query("select distinct o.accountId from BankOperation o where o.date >= :from and o.date < :to order by o.accountId")
    List<String> findActiveAccountIds(Instant from, Instant to);

    List<BankOperation> findTop100ByPublishedFalseOrderByDate();
}
