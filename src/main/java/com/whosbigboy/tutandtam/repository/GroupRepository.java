package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.GroupEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GroupRepository extends JpaRepository<GroupEntity, String> {
    Optional<GroupEntity> findByGuideId(String guideId);

    List<GroupEntity> findByGuideIdOrderByCreationDatetimeDesc(String guideId);

    List<GroupEntity> findByTourId(String tourId);

    List<GroupEntity> findByTourIdAndStatusOrderByStartDateAsc(String tourId, String status);

    List<GroupEntity> findByGuideIdAndStatusNot(String guideId, String status);

    @Query("select g from GroupEntity g where g.status = 'OPEN' and g.startDate is not null and g.finishDate is not null "
            + "and g.startDate > :now and g.tourId = :tourId order by g.startDate asc")
    List<GroupEntity> findUpcomingOpenByTour(@Param("tourId") String tourId,
                                             @Param("now") java.time.Instant now);

    @Query("select g from GroupEntity g where g.status = 'OPEN' and g.startDate is not null "
            + "and g.startDate <= :threshold")
    List<GroupEntity> findOpenStartingBefore(@Param("threshold") java.time.Instant threshold);

    @Query("select g from GroupEntity g where (:q = '' or lower(g.name) like lower(concat('%', :q, '%'))) "
            + "and (:tourId = '' or g.tourId = :tourId) "
            + "and (:status = '' or g.status = :status) "
            + "and (:guideId = '' or g.guideId = :guideId) "
            + "and (g.startDate is not null and g.startDate >= :dateFrom) "
            + "and (g.startDate is not null and g.startDate <= :dateTo) "
            + "order by g.startDate asc nulls last")
    List<GroupEntity> searchFiltered(@Param("q") String q, @Param("tourId") String tourId,
                                     @Param("status") String status, @Param("guideId") String guideId,
                                     @Param("dateFrom") java.time.Instant dateFrom,
                                     @Param("dateTo") java.time.Instant dateTo);

    @Query("select g from GroupEntity g where (:q = '' or lower(g.name) like lower(concat('%', :q, '%'))) "
            + "and (:tourId = '' or g.tourId = :tourId)")
    Page<GroupEntity> search(@Param("q") String q, @Param("tourId") String tourId, Pageable pageable);
}
