package com.whosbigboy.tutandtam.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record ContractAuthRequest(
            @NotBlank @Size(max = 100) String contractNumber,
            @jakarta.validation.constraints.Positive(message = "Telegram ID должен быть положительным числом")
            Long tgId,
            @Size(max = 100, message = "Telegram username слишком длинный") String username
    ) {
    }

    /** Первый контакт с ботом: /start присылает chat id и username (если он задан в Telegram). */
    public record TelegramStartRequest(
            @NotNull(message = "Не указан Telegram ID")
            @jakarta.validation.constraints.Positive(message = "Telegram ID должен быть положительным числом")
            Long tgId,
            @Size(max = 100, message = "Telegram username слишком длинный") String username
    ) {
    }

    public record TelegramPendingMessage(String id, String text) {
    }

    public record TelegramStartResponse(
            boolean linked,
            String touristId,
            List<TelegramPendingMessage> pending
    ) {
    }

    public record TelegramDeliveredRequest(
            @NotNull(message = "Не указан Telegram ID")
            @jakarta.validation.constraints.Positive(message = "Telegram ID должен быть положительным числом")
            Long tgId,
            @NotNull(message = "Не указан список уведомлений")
            @Size(max = 20, message = "Слишком много уведомлений")
            List<@NotBlank String> notificationIds
    ) {
    }

    /** Привязка Telegram chat id к туристу после входа по договору. */
    public record TouristTelegramRequest(
            @NotNull(message = "Не указан Telegram ID")
            @jakarta.validation.constraints.Positive(message = "Telegram ID должен быть положительным числом")
            Long tgId
    ) {
    }

    public record ContractAuthResponse(
            boolean found,
            List<TouristIdentity> members,
            String matchedTouristId,
            String matchedFio
    ) {
    }

    public record TouristIdentity(
            String touristId,
            String fio
    ) {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 100) String email,
            @NotBlank @Size(max = 100) String password
    ) {
    }

    /** Ответ входа. При ошибке authenticated=false, остальные поля null, HTTP 200 не маскирует отказ. */
    public record LoginResponse(
            boolean authenticated,
            String userId,
            String fio,
            String role,
            String token
    ) {
    }

    public record TouristLoginRequest(
            @NotBlank @Size(max = 100) String contractNumber,
            @NotBlank @Size(max = 36) String touristId
    ) {
    }

    public record SupportRequest(
            @NotBlank @Size(max = 1000) String message
    ) {
    }

    public record FeedbackRequest(
            @NotBlank @Size(max = 36) String tourId,
            @NotNull @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(5) Integer rating,
            @NotBlank @Size(max = 255) String text
    ) {
    }

    /** Привязка аккаунта соцсети (telegram chat id) к туристу или гиду. */
    public record SocialIdRequest(
            @NotBlank @Size(max = 100) String socialId
    ) {
    }

    /** Самостоятельная регистрация менеджера из Telegram-бота. */
    public record ManagerRegisterRequest(
            @NotBlank(message = "Укажите ФИО")
            @Size(max = 100, message = "ФИО не должно быть длиннее 100 символов") String fio,
            @NotBlank(message = "Укажите email")
            @Email(message = "Некорректный email")
            @Size(max = 100, message = "Email не должен быть длиннее 100 символов") String email
    ) {
    }

    /** Пароль возвращается один раз; в БД хранится только BCrypt-хэш. */
    public record ManagerRegisterResponse(
            boolean success,
            String message,
            String password
    ) {
    }
}
