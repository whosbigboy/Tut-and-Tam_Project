package com.whosbigboy.tutandtam.service;

import java.util.List;

/**
 * Событие изменения программы тура. Публикуется внутри транзакции,
 * а обрабатывается уже после коммита, чтобы уведомление не ушло при откате.
 */
public record ProgramChangeEvent(String tourId, List<ProgramChange> changes) {
}
