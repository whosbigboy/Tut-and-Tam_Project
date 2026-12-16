package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.GroupProgramItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface GroupProgramItemRepository extends JpaRepository<GroupProgramItem, String> {
    @Query("select g from GroupProgramItem g where (:tourId = '' or g.groupId in (select x.id from GroupEntity x where x.tourId = :tourId)) "
            + "and (:groupId = '' or g.groupId = :groupId) "
            + "and (:status is null or g.status = :status or (:status = 0 and g.manualStatus = false and g.finishDate > :now)) "
            + "order by g.startDate asc")
    List<GroupProgramItem> searchJournal(@Param("tourId") String tourId, @Param("groupId") String groupId,
                                         @Param("status") Integer status, @Param("now") Instant now);

    @Query("select g from GroupProgramItem g where g.groupId in :groupIds order by g.startDate asc")
    List<GroupProgramItem> findByGroupIdIn(@Param("groupIds") java.util.Collection<String> groupIds);

    List<GroupProgramItem> findByGroupIdOrderByStartDateAsc(String groupId);

    @org.springframework.transaction.annotation.Transactional
    void deleteByGroupId(String groupId);

    List<GroupProgramItem> findByStartDateBetweenAndReminderSentFalse(Instant from, Instant to);
}
