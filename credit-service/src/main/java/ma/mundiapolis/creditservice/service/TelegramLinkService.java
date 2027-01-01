package ma.mundiapolis.creditservice.service;

import ma.mundiapolis.creditservice.config.CreditProperties;
import ma.mundiapolis.creditservice.domain.ClientIdentity;
import ma.mundiapolis.creditservice.domain.TelegramLink;
import ma.mundiapolis.creditservice.domain.TelegramLinkCode;
import ma.mundiapolis.creditservice.repository.TelegramLinkCodeRepository;
import ma.mundiapolis.creditservice.repository.TelegramLinkRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
public class TelegramLinkService {

    private final TelegramLinkRepository links;
    private final TelegramLinkCodeRepository codes;
    private final CreditProperties properties;

    public TelegramLinkService(TelegramLinkRepository links, TelegramLinkCodeRepository codes,
                               CreditProperties properties) {
        this.links = links;
        this.codes = codes;
        this.properties = properties;
    }

    /** Génère un code pour le client connecté ; ses codes précédents sont annulés. */
    @Transactional
    public TelegramLinkCode createCode(ClientIdentity client) {
        codes.deleteByOwner(client.sub());
        return codes.save(new TelegramLinkCode(RandomCodes.next(8), client,
                Instant.now().plus(properties.linkCodeValidity())));
    }

    @Transactional
    public TelegramLink link(String rawCode, String chatId) {
        String code = rawCode == null ? "" : rawCode.strip().toUpperCase(Locale.ROOT);
        Optional<TelegramLinkCode> found = codes.findById(code);
        if (found.isEmpty() || found.get().getExpiresAt().isBefore(Instant.now()) || codes.consume(code) != 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Code invalide ou expiré. Générez un nouveau code depuis votre espace E-Bank.");
        }
        ClientIdentity client = found.get().getClient();
        links.deleteByOwnerOrChat(client.sub(), chatId);
        return links.save(new TelegramLink(chatId, client, Instant.now()));
    }

    @Transactional(readOnly = true)
    public ClientIdentity requireClient(String chatId) {
        return links.findById(chatId).map(TelegramLink::getClient).orElseThrow(() ->
                new BusinessException(HttpStatus.FORBIDDEN, "Ce compte Telegram n'est associé à aucun client E-Bank."));
    }

    @Transactional(readOnly = true)
    public Optional<TelegramLink> findByOwner(String sub) {
        return links.findByOwner(sub);
    }

    @Transactional
    public void unlink(String sub) {
        links.findByOwner(sub).ifPresent(links::delete);
        codes.deleteByOwner(sub);
    }
}
