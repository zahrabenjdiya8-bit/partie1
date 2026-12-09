package ma.mundiapolis.customerservice.service;

public class DuplicateCustomerEmailException extends RuntimeException {
    public DuplicateCustomerEmailException(String email) {
        super("Cette adresse e-mail est déjà utilisée : " + email);
    }
}
