package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.Contract;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Заглушка оплаты: всегда успешна. Заменяется реальным шлюзом через реализацию
 * {@link PaymentService}; остальной код менять не нужно.
 */
@Service
public class StubPaymentService implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(StubPaymentService.class);

    @Override
    public PaymentResult pay(Contract contract) {
        BigDecimal amount = contract.getTotalPrice();
        log.info("Stub payment approved for contract {} amount {}", contract.getNumber(), amount);
        return PaymentResult.ok(amount);
    }
}
