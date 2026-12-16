package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.TourProgramItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TourProgramItemRepository extends JpaRepository<TourProgramItem, String> {
    List<TourProgramItem> findByTourIdOrderByDayOffsetAscStartTimeMinutesAscSortOrderAsc(String tourId);

    boolean existsByTourId(String tourId);

    boolean existsByEventId(String eventId);
}
