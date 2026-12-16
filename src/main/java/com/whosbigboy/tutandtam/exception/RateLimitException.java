package com.whosbigboy.tutandtam.exception;

/** Слишком много неудачных попыток ввода номера договора. */
public class RateLimitException extends RuntimeException {
    public RateLimitException(String message) {
        super(message);
    }
}
