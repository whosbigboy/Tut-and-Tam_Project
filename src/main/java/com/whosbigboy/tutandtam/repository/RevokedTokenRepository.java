package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.RevokedToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, String> {
    long deleteByExpiresAtBefore(Instant moment);
}
