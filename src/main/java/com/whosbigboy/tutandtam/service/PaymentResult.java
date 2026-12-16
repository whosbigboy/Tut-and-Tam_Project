package com.whosbigboy.tutandtam.service;

import java.math.BigDecimal;

public record PaymentResult(boolean success, String transactionId, String message, BigDecimal amount) {

    public static PaymentResult ok(BigDecimal amount) {
        return new PaymentResult(true, "STUB-" + System.nanoTime(), "Оплата прошла успешно", amount);
    }

    public static PaymentResult failed(String message) {
        return new PaymentResult(false, null, message, null);
    }
}
