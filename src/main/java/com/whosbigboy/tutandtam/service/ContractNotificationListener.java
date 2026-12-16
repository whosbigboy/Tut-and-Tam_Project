package com.whosbigboy.tutandtam.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Запускает фоновое уведомление только после успешного коммита оплаты. */
@Component
public class ContractNotificationListener {

    private final ContractNotifier notifier;

    public ContractNotificationListener(ContractNotifier notifier) {
        this.notifier = notifier;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onContractCreated(ContractCreatedEvent event) {
        notifier.notifyCreated(event.contractId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onContractPaid(ContractPaidEvent event) {
        notifier.notifyPaid(event.contractId());
    }
}
