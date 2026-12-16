package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.TouristsGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface TouristsGroupRepository extends JpaRepository<TouristsGroup, String> {
    List<TouristsGroup> findByTouristId(String touristId);

    List<TouristsGroup> findByGroupId(String groupId);

    Page<TouristsGroup> findByGroupId(String groupId, Pageable pageable);

    boolean existsByTouristId(String touristId);

    boolean existsByGroupId(String groupId);

    boolean existsByGroupIdAndTouristId(String groupId, String touristId);

    @Query("select coalesce(sum(m.numberOfParticipants), 0) from TouristsGroup m, GroupEntity g "
            + "where m.groupId = g.id and g.tourId = :tourId")
    long sumParticipantsByTour(@Param("tourId") String tourId);

    @Query("select coalesce(sum(coalesce(m.numberOfParticipants, 1)), 0) from TouristsGroup m "
            + "where m.groupId = :groupId")
    long sumParticipantsByGroup(@Param("groupId") String groupId);
}
