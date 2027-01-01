package ma.mundiapolis.statementservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StatementRepository extends JpaRepository<Statement, UUID> {

    boolean existsByAccountIdAndMonth(String accountId, String month);

    List<Statement> findByCustomerIdOrderByMonthDescAccountId(Long customerId);

    List<Statement> findByMonthOrderByCustomerIdAscAccountIdAsc(String month);
}
