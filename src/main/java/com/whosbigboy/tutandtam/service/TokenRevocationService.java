package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.RevokedToken;
import com.whosbigboy.tutandtam.repository.RevokedTokenRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class TokenRevocationService {

    private final RevokedTokenRepository repository;

    public TokenRevocationService(RevokedTokenRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public boolean isRevoked(String jti) {
        return jti != null && !jti.isBlank() && repository.existsById(jti);
    }

    @Transactional
    public void revoke(String jti, Instant expiresAt) {
        if (jti == null || jti.isBlank() || expiresAt == null || !expiresAt.isAfter(Instant.now())) {
            return;
        }
        if (repository.existsById(jti)) {
            return;
        }
        RevokedToken token = new RevokedToken();
        token.setJti(jti);
        token.setExpiresAt(expiresAt);
        repository.save(token);
    }

    /** Периодически удаляет записи, срок действия которых уже истёк сам по себе. */
    @Scheduled(fixedDelayString = "${app.jwt.revocation-cleanup-ms:3600000}", initialDelayString = "${app.jwt.revocation-cleanup-initial-delay-ms:60000}")
    @Transactional
    public void cleanupExpired() {
        repository.deleteByExpiresAtBefore(Instant.now());
    }
}
