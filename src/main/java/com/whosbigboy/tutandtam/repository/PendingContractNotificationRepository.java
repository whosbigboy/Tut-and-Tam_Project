package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.PendingContractNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PendingContractNotificationRepository extends JpaRepository<PendingContractNotification, String> {
    List<PendingContractNotification> findByTouristIdAndSentAtIsNullOrderByCreatedAtAsc(String touristId);

    List<PendingContractNotification> findByTouristIdInAndSentAtIsNullOrderByCreatedAtAsc(List<String> touristIds);

    Optional<PendingContractNotification> findByContractIdAndTouristIdAndKind(String contractId, String touristId,
                                                                              String kind);

    void deleteByContractId(String contractId);
}
