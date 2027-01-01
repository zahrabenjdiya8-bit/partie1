package ma.mundiapolis.creditservice.service;

import java.security.SecureRandom;

final class RandomCodes {

    // Sans 0/O ni 1/I, faciles à confondre lors d'une recopie
    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();

    private RandomCodes() {
    }

    static String next(int length) {
        StringBuilder code = new StringBuilder(length);
        for (int i = 0; i < length; i++) code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return code.toString();
    }
}
