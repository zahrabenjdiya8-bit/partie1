package ma.mundiapolis.creditservice.repository;

import ma.mundiapolis.creditservice.domain.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, String> {

    @Modifying
    @Query("delete from TelegramLinkCode c where c.client.sub = :sub")
    void deleteByOwner(String sub);

    /** Retourne 1 uniquement pour l'appel qui consomme réellement le code. */
    @Modifying
    @Query("delete from TelegramLinkCode c where c.code = :code")
    int consume(String code);
}
