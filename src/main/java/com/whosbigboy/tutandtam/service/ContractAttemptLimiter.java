package com.whosbigboy.tutandtam.service;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ограничение перебора номеров договора из бота: не более 5 неудачных попыток за 10 минут
 * на один Telegram chat id. Хранится в памяти процесса — для учебного проекта этого достаточно.
 */
@Component
public class ContractAttemptLimiter {

    public static final int MAX_FAILURES = 5;
    public static final Duration WINDOW = Duration.ofMinutes(10);

    private final Map<Long, Deque<Instant>> failures = new ConcurrentHashMap<>();

    public boolean isBlocked(Long tgId) {
        if (tgId == null) {
            return false;
        }
        Deque<Instant> attempts = failures.get(tgId);
        if (attempts == null) {
            return false;
        }
        synchronized (attempts) {
            prune(attempts, Instant.now());
            return attempts.size() >= MAX_FAILURES;
        }
    }

    public void recordFailure(Long tgId) {
        if (tgId == null) {
            return;
        }
        Deque<Instant> attempts = failures.computeIfAbsent(tgId, key -> new ArrayDeque<>());
        synchronized (attempts) {
            Instant now = Instant.now();
            prune(attempts, now);
            attempts.addLast(now);
        }
    }

    public void reset(Long tgId) {
        if (tgId != null) {
            failures.remove(tgId);
        }
    }

    private void prune(Deque<Instant> attempts, Instant now) {
        Instant threshold = now.minus(WINDOW);
        while (!attempts.isEmpty() && attempts.peekFirst().isBefore(threshold)) {
            attempts.pollFirst();
        }
    }
}
