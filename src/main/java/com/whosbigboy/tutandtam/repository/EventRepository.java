package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.EventEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface EventRepository extends JpaRepository<EventEntity, String> {

    @Query("select e from EventEntity e where lower(e.name) like lower(concat('%', :q, '%')) "
            + "and (:type = -1 or e.type = :type) "
            + "and e.duration >= :durationFrom and e.duration <= :durationTo")
    Page<EventEntity> search(@Param("q") String q, @Param("from") Instant from, @Param("to") Instant to,
                             @Param("type") Integer type, @Param("durationFrom") Integer durationFrom,
                             @Param("durationTo") Integer durationTo, Pageable pageable);
}
