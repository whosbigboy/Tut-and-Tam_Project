package com.whosbigboy.tutandtam.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Уведомление отправляется после коммита и в отдельном потоке,
 * поэтому HTTP-ответ менеджеру не ждёт мессенджер.
 */
@Component
public class ProgramChangeListener {

    private final ProgramChangeNotifier notifier;

    public ProgramChangeListener(ProgramChangeNotifier notifier) {
        this.notifier = notifier;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onProgramChanged(ProgramChangeEvent event) {
        notifier.notifyChanges(event.tourId(), event.changes());
    }
}
