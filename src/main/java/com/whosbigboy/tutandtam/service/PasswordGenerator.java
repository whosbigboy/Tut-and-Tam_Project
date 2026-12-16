package com.whosbigboy.tutandtam.service;

import java.security.SecureRandom;

/**
 * Криптостойкая генерация паролей для самостоятельной регистрации менеджера.
 * Пароль не логируется и не сохраняется в открытом виде.
 */
public final class PasswordGenerator {

    private static final int DEFAULT_LENGTH = 16;
    private static final char[] ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%^&*".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordGenerator() {
    }

    public static String generate() {
        return generate(DEFAULT_LENGTH);
    }

    public static String generate(int length) {
        if (length < 12) {
            throw new IllegalArgumentException("Пароль должен быть не короче 12 символов");
        }
        StringBuilder result = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            result.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return result.toString();
    }
}
