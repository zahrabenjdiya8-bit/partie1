package ma.mundiapolis.creditservice.service;

import org.springframework.http.HttpStatus;

/** Refus métier dont le message peut être présenté tel quel à l'utilisateur. */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
