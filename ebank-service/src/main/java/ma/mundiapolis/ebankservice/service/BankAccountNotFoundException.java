package ma.mundiapolis.ebankservice.service;

public class BankAccountNotFoundException extends RuntimeException {
    public BankAccountNotFoundException(String id) {
        super("Compte bancaire introuvable : " + id);
    }
}
