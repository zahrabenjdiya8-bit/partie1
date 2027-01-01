package ma.mundiapolis.creditservice.domain;

import jakarta.persistence.*;

import java.time.Instant;

/** Code à usage unique et de courte durée, généré depuis une session Angular authentifiée. */
@Entity
@Table(name = "telegram_link_codes")
public class TelegramLinkCode {

    @Id
    private String code;

    @Embedded
    private ClientIdentity client;

    @Column(nullable = false)
    private Instant expiresAt;

    protected TelegramLinkCode() {
    }

    public TelegramLinkCode(String code, ClientIdentity client, Instant expiresAt) {
        this.code = code;
        this.client = client;
        this.expiresAt = expiresAt;
    }

    public String getCode() { return code; }
    public ClientIdentity getClient() { return client; }
    public Instant getExpiresAt() { return expiresAt; }
}
