package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.Tourist;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TouristRepository extends JpaRepository<Tourist, String> {
    List<Tourist> findAllByTgUsernameIgnoreCase(String tgUsername);

    Optional<Tourist> findByTgId(Long tgId);

    Optional<Tourist> findFirstByFioIgnoreCaseAndBirthdateAndPhoneNumber(String fio, Instant birthdate, String phoneNumber);

    List<Tourist> findByIdIn(Collection<String> ids);

    @Query("select t from Tourist t where (:q = '' or lower(t.fio) like lower(concat('%', :q, '%')) "
            + "or lower(coalesce(t.email, '')) like lower(concat('%', :q, '%')) "
            + "or lower(coalesce(t.tgUsername, '')) like lower(concat('%', :q, '%')) "
            + "or coalesce(t.phoneNumber, '') like concat('%', :q, '%'))")
    Page<Tourist> search(@Param("q") String q, Pageable pageable);
}
