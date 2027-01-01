package ma.mundiapolis.ebankservice.service;

public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException() {
        super("Solde insuffisant pour enregistrer ce débit.");
    }
}
