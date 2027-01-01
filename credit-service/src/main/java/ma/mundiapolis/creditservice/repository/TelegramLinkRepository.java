package ma.mundiapolis.creditservice.repository;

import ma.mundiapolis.creditservice.domain.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, String> {

    @Query("select l from TelegramLink l where l.client.sub = :sub")
    Optional<TelegramLink> findByOwner(String sub);

    @Modifying
    @Query("delete from TelegramLink l where l.client.sub = :sub or l.chatId = :chatId")
    void deleteByOwnerOrChat(String sub, String chatId);
}
