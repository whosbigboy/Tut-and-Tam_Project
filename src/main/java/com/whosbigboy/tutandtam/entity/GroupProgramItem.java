package com.whosbigboy.tutandtam.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Пункт программы конкретной группы с уже рассчитанными датами и временем. */
@Entity
@Table(name = "group_program_items")
public class GroupProgramItem {

    @Id
    @Column(name = "uuid", length = 36)
    private String id;

    @Column(name = "groups_uuid", nullable = false, length = 36)
    private String groupId;

    @Column(name = "day_offset", nullable = false)
    private Integer dayOffset;

    @Column(name = "event_id", length = 36)
    private String eventId;

    @Column(name = "event_description", length = 500)
    private String eventDescription;

    @Column(name = "manual_status", nullable = false)
    private Boolean manualStatus;

    @Column(name = "event_name", nullable = false, length = 100)
    private String eventName;

    @Column(name = "start_date", nullable = false)
    private Instant startDate;

    @Column(name = "finish_date", nullable = false)
    private Instant finishDate;

    @Column(name = "duration", nullable = false)
    private Integer duration;

    @Column(name = "type", nullable = false)
    private Integer type;

    @Column(name = "status", nullable = false)
    private Integer status;

    @Column(name = "reminder_sent", nullable = false)
    private Boolean reminderSent;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public Instant getStartDate() {
        return startDate;
    }

    public void setStartDate(Instant startDate) {
        this.startDate = startDate;
    }

    public Instant getFinishDate() {
        return finishDate;
    }

    public void setFinishDate(Instant finishDate) {
        this.finishDate = finishDate;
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Boolean getReminderSent() {
        return reminderSent;
    }

    public void setReminderSent(Boolean reminderSent) {
        this.reminderSent = reminderSent;
    }

    public Integer getDayOffset() {
        return dayOffset;
    }

    public void setDayOffset(Integer dayOffset) {
        this.dayOffset = dayOffset;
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

    public Boolean getManualStatus() {
        return manualStatus;
    }

    public void setManualStatus(Boolean manualStatus) {
        this.manualStatus = manualStatus;
    }
}
