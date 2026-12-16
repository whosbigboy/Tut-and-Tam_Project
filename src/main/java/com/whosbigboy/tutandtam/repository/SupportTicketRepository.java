package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.SupportTicket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, String> {
    Page<SupportTicket> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

    Page<SupportTicket> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("select t from SupportTicket t where (:status = '' or t.status = :status) "
            + "and (:tourId = '' or t.tourId = :tourId) "
            + "and (:groupId = '' or t.groupId = :groupId) "
            + "and t.createdAt >= :from and t.createdAt <= :to")
    Page<SupportTicket> search(@Param("status") String status, @Param("tourId") String tourId,
                               @Param("groupId") String groupId, @Param("from") Instant from,
                               @Param("to") Instant to, Pageable pageable);

    long countByStatus(String status);

    List<SupportTicket> findByTouristIdOrderByCreatedAtDesc(String touristId);
}
