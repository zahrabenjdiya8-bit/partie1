package ma.mundiapolis.creditservice.domain;

import jakarta.persistence.*;

import java.time.Instant;

/** Association entre une conversation Telegram et un client authentifié. */
@Entity
@Table(name = "telegram_links", uniqueConstraints = @UniqueConstraint(columnNames = "owner_sub"))
public class TelegramLink {

    @Id
    private String chatId;

    @Embedded
    private ClientIdentity client;

    @Column(nullable = false)
    private Instant linkedAt;

    protected TelegramLink() {
    }

    public TelegramLink(String chatId, ClientIdentity client, Instant linkedAt) {
        this.chatId = chatId;
        this.client = client;
        this.linkedAt = linkedAt;
    }

    public String getChatId() { return chatId; }
    public ClientIdentity getClient() { return client; }
    public Instant getLinkedAt() { return linkedAt; }
}
