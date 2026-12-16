package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.Contract;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContractRepository extends JpaRepository<Contract, String> {
    Optional<Contract> findByNumber(String number);

    boolean existsByNumber(String number);

    List<Contract> findByTourId(String tourId);

    List<Contract> findByGroupId(String groupId);

    Page<Contract> findByTourIdIsNotNull(Pageable pageable);

    Page<Contract> findByTourIdIsNotNullAndStatus(String status, Pageable pageable);

    @org.springframework.data.jpa.repository.Query(
            "select c from Contract c where c.tourId is not null "
                    + "and (:status = '' or c.status = :status) "
                    + "and (:tourId = '' or c.tourId = :tourId) "
                    + "and c.createdAt >= :from and c.createdAt <= :to")
    Page<Contract> searchManager(@org.springframework.data.repository.query.Param("status") String status,
                                 @org.springframework.data.repository.query.Param("tourId") String tourId,
                                 @org.springframework.data.repository.query.Param("from") java.time.Instant from,
                                 @org.springframework.data.repository.query.Param("to") java.time.Instant to,
                                 Pageable pageable);

    @org.springframework.data.jpa.repository.Query(
            "select coalesce(sum(c.touristsCount), 0) from Contract c "
                    + "where c.tourId = :tourId and c.status is not null and c.status <> 'CANCELLED'")
    long sumActiveTourists(@org.springframework.data.repository.query.Param("tourId") String tourId);

    @org.springframework.data.jpa.repository.Query(
            "select coalesce(sum(c.touristsCount), 0) from Contract c "
                    + "where c.groupId = :groupId and c.status in ('CREATED', 'PENDING_PAYMENT')")
    long sumPendingTouristsByGroup(@org.springframework.data.repository.query.Param("groupId") String groupId);
}
