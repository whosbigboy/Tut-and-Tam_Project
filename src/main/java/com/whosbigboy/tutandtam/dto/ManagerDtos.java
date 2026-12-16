package com.whosbigboy.tutandtam.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ManagerDtos {
    private ManagerDtos() {
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages,
                                  String sort) {
    }

    // ---------- Дашборд ----------

    public record UpcomingEvent(
            String journalId,
            String tourId,
            String tourName,
            String eventName,
            Instant startsAt,
            String colorStatus
    ) {
    }

    public record DashboardResponse(
            long activeTours,
            long currentGroups,
            long tourists,
            long eventsToday,
            double averageRating,
            long openSupportTickets,
            List<UpcomingEvent> upcomingEvents,
            List<SupportTicketResponse> latestSupportTickets,
            List<CurrentGroupResponse> groups
    ) {
    }

    public record CurrentGroupResponse(
            String groupId,
            String groupName,
            String tourId,
            String tourName,
            Integer participants
    ) {
    }

    // ---------- Таймлайн / карта приключений ----------

    public record TimelinePoint(
            String journalId,
            String eventId,
            String eventName,
            Instant eventDate,
            String statusLabel,
            String colorStatus
    ) {
    }

    public record TimelineResponse(
            String tourId,
            String tourName,
            Instant startDate,
            Instant finishDate,
            List<TimelinePoint> points
    ) {
    }

    // ---------- Туристы ----------

    public record TouristRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 100) String fio,
            Instant birthdate,
            @jakarta.validation.constraints.Size(max = 11) String phoneNumber,
            @jakarta.validation.constraints.Email @jakarta.validation.constraints.Size(max = 100) String email,
            Instant createdAt,
            @jakarta.validation.constraints.Size(max = 100) String tgUsername,
            @jakarta.validation.constraints.Min(0) Integer medicalType
    ) {
    }

    public record TouristResponse(
            String id, String fio, Instant birthdate, String phoneNumber, String email,
            Instant createdAt, String tgUsername, Integer medicalType
    ) {
    }

    // ---------- Туры ----------

    public record TourRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 100) String name,
            @jakarta.validation.constraints.Size(max = 255) String description,
            @jakarta.validation.constraints.NotNull Boolean active,
            @jakarta.validation.constraints.Size(max = 100) String direction,
            @jakarta.validation.constraints.Size(max = 100) String country,
            @jakarta.validation.constraints.Size(max = 64) String timezone,
            @jakarta.validation.constraints.Size(max = 500) String imageUrl,
            @jakarta.validation.constraints.DecimalMin("0") BigDecimal price,
            Instant startDate,
            Instant finishDate,
            @jakarta.validation.constraints.Min(0) Integer capacity,
            @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(60) Integer durationDays
    ) {
    }

    public record TourResponse(
            String id, String name, String description, Boolean active, String direction,
            String country, String timezone, String imageUrl,
            BigDecimal price, Instant startDate, Instant finishDate, Integer capacity,
            Integer durationDays, long groups, long events, Instant createdAt
    ) {
    }

    // ---------- Группы ----------

    public record GroupRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 100) String name,
            Instant creationDatetime,
            @jakarta.validation.constraints.Size(max = 36) String managerId,
            @jakarta.validation.constraints.Size(max = 36) String guideId,
            @jakarta.validation.constraints.Size(max = 36) String tourId,
            Instant startDate,
            Instant finishDate,
            @jakarta.validation.constraints.Min(2) @jakarta.validation.constraints.Max(10) Integer capacity,
            @jakarta.validation.constraints.Size(max = 20) String status
    ) {
    }

    public record GroupResponse(
            String id, String name, Instant creationDatetime, String managerId,
            String guideId, String guideName, String tourId, String tourName, Integer participants,
            Instant startDate, Instant finishDate, Integer capacity, String status, Integer freeSeats
    ) {
    }

    // ---------- Программа тура (шаблон) и программа группы ----------

    public record TemplateProgramRequest(
            @jakarta.validation.constraints.Size(max = 36) String eventId,
            @jakarta.validation.constraints.Min(0) Integer dayOffset,
            @jakarta.validation.constraints.Min(0)
            @jakarta.validation.constraints.Max(1439) Integer startTimeMinutes,
            @jakarta.validation.constraints.Size(max = 100) String eventName,
            @jakarta.validation.constraints.Min(1)
            @jakarta.validation.constraints.Max(1440) Integer duration,
            @jakarta.validation.constraints.Min(0)
            @jakarta.validation.constraints.Max(4) Integer type,
            @jakarta.validation.constraints.Min(0)
            @jakarta.validation.constraints.Max(1439) Integer finishTimeMinutes
    ) {
    }

    public record TemplateProgramResponse(
            String id, String tourId, Integer dayOffset, Integer startTimeMinutes, String startTime,
            String eventName, Integer duration, Integer type, String typeLabel,
            String eventId, String description, Integer finishTimeMinutes, String finishTime
    ) {
    }

    public record GroupProgramUpdateRequest(
            @jakarta.validation.constraints.Size(max = 100) String eventName,
            @jakarta.validation.constraints.NotNull Instant startDate,
            Instant finishDate,
            @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(1440) Integer duration,
            @jakarta.validation.constraints.Min(0) @jakarta.validation.constraints.Max(4) Integer type,
            @jakarta.validation.constraints.Min(0) @jakarta.validation.constraints.Max(4) Integer status,
            Boolean autoStatus
    ) {
    }

    public record GroupProgramResponse(
            String id, String groupId, String eventName, Instant startDate, Instant finishDate,
            Integer duration, Integer type, String typeLabel, Integer status, String statusLabel,
            Boolean reminderSent, String eventId, String description, Integer dayOffset,
            Boolean manualStatus
    ) {
    }

    public record GroupProgramEntry(
            String id, String groupId, String groupName, String tourId, String tourName,
            String eventId, String eventName, String description, Instant startDate, Instant finishDate,
            Integer duration, Integer type, String typeLabel, Integer dayOffset,
            Integer status, String statusLabel, String colorStatus, Boolean manualStatus,
            Boolean reminderSent
    ) {
    }

    public record GuideOption(String id, String fio, String email, String socialId) {
    }

    // ---------- Профиль менеджера ----------

    public record ManagerProfileResponse(String id, String fio, String email) {
    }

    public record UpdateProfileRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 100) String fio
    ) {
    }

    // ---------- Мероприятия ----------

    public record EventRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 100) String name,
            Instant datetime,
            @jakarta.validation.constraints.Size(max = 500) String description,
            @jakarta.validation.constraints.NotNull
            @jakarta.validation.constraints.Min(1)
            @jakarta.validation.constraints.Max(1440) Integer duration,
            @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Min(0) Integer type
    ) {
    }

    public record EventResponse(String id, String name, Instant datetime, Integer duration, Integer type,
                                String typeLabel, String description) {
    }

    // ---------- Журнал ----------

    public record JournalRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 36) String tourId,
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 36) String eventId,
            @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Min(0) Integer status,
            @jakarta.validation.constraints.NotNull Instant startDate,
            Instant finishDate
    ) {
    }

    public record JournalResponse(
            String id, String tourId, String tourName, String eventId, String eventName, Instant eventDate,
            Integer status, String statusLabel, String colorStatus, Instant startDate, Instant finishDate,
            Boolean reminderSent
    ) {
    }

    public record GroupMemberRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 36) String touristId,
            @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Min(1) Integer numberOfParticipants
    ) {
    }

    public record GroupMemberResponse(
            String id, String touristId, String touristFio, String groupId, Integer numberOfParticipants
    ) {
    }

    // ---------- Поддержка ----------

    public record SupportTicketResponse(
            String id, String touristId, String touristFio, String groupId, String groupName,
            String tourId, String tourName, String managerId, String managerEmail,
            String message, String status, Instant createdAt, Instant resolvedAt
    ) {
    }

    // ---------- Диагностика почты ----------

    public record MailTestRequest(
            @jakarta.validation.constraints.NotBlank(message = "Укажите email")
            @jakarta.validation.constraints.Email(message = "Укажите корректный email")
            @jakarta.validation.constraints.Size(max = 100, message = "Email слишком длинный")
            String to
    ) {
    }

    public record MailTestResponse(boolean accepted, int telegram, int emails) {
    }
}
