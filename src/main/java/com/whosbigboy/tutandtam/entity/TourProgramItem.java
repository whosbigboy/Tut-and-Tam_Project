package com.whosbigboy.tutandtam.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Пункт шаблона программы тура: день от старта и локальное время в часовом поясе тура. */
@Entity
@Table(name = "tour_program_items")
public class TourProgramItem {

    @Id
    @Column(name = "uuid", length = 36)
    private String id;

    @Column(name = "tours_uuid", nullable = false, length = 36)
    private String tourId;

    @Column(name = "event_id", length = 36)
    private String eventId;

    @Column(name = "event_description", length = 500)
    private String eventDescription;

    @Column(name = "day_offset", nullable = false)
    private Integer dayOffset;

    @Column(name = "start_time_minutes", nullable = false)
    private Integer startTimeMinutes;

    @Column(name = "event_name", nullable = false, length = 100)
    private String eventName;

    @Column(name = "duration", nullable = false)
    private Integer duration;

    @Column(name = "type", nullable = false)
    private Integer type;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTourId() {
        return tourId;
    }

    public void setTourId(String tourId) {
        this.tourId = tourId;
    }

    public Integer getDayOffset() {
        return dayOffset;
    }

    public void setDayOffset(Integer dayOffset) {
        this.dayOffset = dayOffset;
    }

    public Integer getStartTimeMinutes() {
        return startTimeMinutes;
    }

    public void setStartTimeMinutes(Integer startTimeMinutes) {
        this.startTimeMinutes = startTimeMinutes;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public Integer getDuration() {
        return duration;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    public Integer getType() {
        return type;
    }

    public void setType(Integer type) {
        this.type = type;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getEventDescription() {
        return eventDescription;
    }

    public void setEventDescription(String eventDescription) {
        this.eventDescription = eventDescription;
    }
}
