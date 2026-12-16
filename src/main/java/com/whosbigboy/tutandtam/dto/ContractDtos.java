package com.whosbigboy.tutandtam.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** DTO договоров-заявок и публичного каталога. */
public final class ContractDtos {
    private ContractDtos() {
    }

    public record PublicGroupResponse(
            String id,
            String name,
            Instant startDate,
            Instant finishDate,
            Integer capacity,
            Integer freeSeats,
            Integer participants,
            String guideId,
            String guideName
    ) {
    }

    public record PublicGuideResponse(String id, String fio, boolean busy) {
    }

    public record TouristRequest(
            @NotBlank(message = "Укажите ФИО")
            @Size(max = 100, message = "ФИО не должно быть длиннее 100 символов")
            String fio,
            @NotBlank(message = "Укажите телефон")
            @Size(max = 30, message = "Телефон слишком длинный")
            String phone,
            @NotNull(message = "Укажите дату рождения")
            java.time.LocalDate birthdate,
            @NotNull(message = "Выберите уровень здоровья")
            @Min(value = 0, message = "Уровень здоровья: от 0 до 3")
            @Max(value = 3, message = "Уровень здоровья: от 0 до 3")
            Integer medicalType,
            @jakarta.validation.constraints.Email(message = "Укажите корректный email")
            @Size(max = 100, message = "Email не должен быть длиннее 100 символов")
            String email,
            @Size(max = 100, message = "Telegram username слишком длинный")
            String tgUsername
    ) {
    }

    public record CreateContractRequest(
            @NotBlank(message = "Выберите тур") String tourId,
            @NotNull(message = "Укажите количество туристов")
            @Min(value = 1, message = "Количество туристов должно быть не меньше 1")
            @Max(value = 8, message = "Количество туристов должно быть не больше 8")
            Integer touristsCount,
            @NotNull(message = "Укажите туристов")
            @Size(min = 1, max = 8, message = "В заявке должно быть от 1 до 8 туристов")
            List<@jakarta.validation.Valid TouristRequest> tourists,
            @Size(max = 36, message = "Некорректная группа") String groupId,
            @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
            java.time.LocalDate groupStartDate,
            @Size(max = 36, message = "Некорректный гид") String guideId,
            Boolean soloConfirmed
    ) {
    }

    public record CreateManagerContractRequest(
            @NotBlank(message = "Выберите туриста")
            @Size(max = 36, message = "Некорректный турист") String touristId,
            @NotBlank(message = "Выберите тур")
            @Size(max = 36, message = "Некорректный тур") String tourId
    ) {
    }

    public record ContractTouristDto(String fullName, Integer position) {
    }

    public record ContractResponse(
            String id,
            String contractNumber,
            String tourId,
            String tourName,
            String tourDirection,
            Instant startDate,
            Instant finishDate,
            Integer touristsCount,
            String customerTgUsername,
            String customerEmail,
            BigDecimal totalPrice,
            String status,
            String statusLabel,
            Instant createdAt,
            Instant paidAt,
            Instant notificationSentAt,
            List<ContractTouristDto> tourists,
            String groupId,
            String groupName,
            String guideId,
            String guideName
    ) {
    }

    public record ProgramItem(String name, Instant datetime, Integer duration, String typeLabel,
                              Integer dayOffset, String localTime) {
    }

    /** Публичная карточка/страница тура. Цена — за одного человека. */
    public record PublicTourResponse(
            String id,
            String name,
            String description,
            String direction,
            String country,
            String timezone,
            BigDecimal price,
            Instant startDate,
            Instant finishDate,
            Integer capacity,
            Integer freeSeats,
            long durationDays,
            String imageUrl,
            List<String> included,
            List<ProgramItem> program
    ) {
    }

    public record UpdateContractStatusRequest(
            @NotBlank(message = "Укажите статус") String status
    ) {
    }
}
