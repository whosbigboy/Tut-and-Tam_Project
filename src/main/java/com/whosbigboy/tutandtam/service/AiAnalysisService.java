package com.whosbigboy.tutandtam.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Необязательный ИИ-анализ отчёта. Ключ читается только из окружения,
 * в запрос попадают агрегированные обезличенные данные.
 */
@Service
public class AiAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AiAnalysisService.class);
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.forLanguageTag("ru"));

    private static final String SYSTEM_PROMPT = """
            Ты аналитик туристической компании. На основе переданных агрегированных данных
            кратко, не более 200 слов, опиши итоги тура. Отметь проблемные мероприятия
            (просроченные и отменённые), резюмируй отзывы и дай 2–3 конкретные рекомендации
            менеджеру. Не выдумывай факты и не добавляй сведения, которых нет в данных.
            Не упоминай персональные данные.
            """;

    private final String provider;
    private final String apiKey;
    private final String model;
    private final String url;
    private final Duration timeout;
    private final int maxTokens;
    private final String openRouterApiKey;
    private final String openRouterUrl;
    private final String openRouterModel;
    private final ObjectMapper mapper;
    private final HttpClient client;

    @Autowired
    public AiAnalysisService(
            @Value("${ANTHROPIC_API_KEY:}") String apiKey,
            @Value("${app.ai.model:claude-sonnet-4-5}") String model,
            @Value("${app.ai.url:https://api.anthropic.com/v1/messages}") String url,
            @Value("${app.ai.timeout:PT20S}") Duration timeout,
            @Value("${app.ai.max-tokens:800}") int maxTokens,
            @Value("${app.ai.provider:anthropic}") String provider,
            @Value("${app.ai.openrouter-url:https://openrouter.ai/api/v1/chat/completions}") String openRouterUrl,
            @Value("${app.ai.openrouter-model:openrouter/free}") String openRouterModel,
            @Value("${OPENROUTER_API_KEY:}") String openRouterApiKey) {
        this.provider = provider == null || provider.isBlank() ? "anthropic" : provider.trim().toLowerCase(Locale.ROOT);
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.url = url;
        this.timeout = timeout;
        this.maxTokens = maxTokens;
        this.openRouterApiKey = openRouterApiKey == null ? "" : openRouterApiKey.trim();
        this.openRouterUrl = openRouterUrl;
        this.openRouterModel = openRouterModel;
        this.mapper = new ObjectMapper();
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    /** Конструктор для unit-тестов Anthropic-режима. */
    public AiAnalysisService(String apiKey, String model, String url, Duration timeout, int maxTokens) {
        this(apiKey, model, url, timeout, maxTokens, "anthropic",
                "https://openrouter.ai/api/v1/chat/completions", "openrouter/free", "");
    }

    public record EventInfo(String name, Instant when, String status) {
    }

    public record TourAnalysis(
            String tourName,
            String direction,
            Instant startDate,
            Instant finishDate,
            List<EventInfo> events,
            int done,
            int missed,
            int planned,
            int cancelled,
            double averageRating,
            int reviewCount,
            List<String> reviews
    ) {
    }

    public record Result(String text, boolean generatedByAi) {
    }

    public Result analyze(TourAnalysis data) {
        if ("openrouter".equals(provider)) {
            return analyzeOpenRouter(data);
        }
        if (apiKey.isEmpty()) {
            return new Result(fallback(data, "ключ ANTHROPIC_API_KEY не задан"), false);
        }
        try {
            String prompt = buildPrompt(data);
            ObjectNode body = mapper.createObjectNode();
            body.put("model", model);
            body.put("max_tokens", maxTokens);
            body.put("system", SYSTEM_PROMPT);
            ArrayNode messages = body.putArray("messages");
            ObjectNode message = messages.addObject();
            message.put("role", "user");
            message.put("content", prompt);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Anthropic API returned HTTP {}; using rule-based report summary", response.statusCode());
                return new Result(fallback(data, "сервис анализа недоступен"), false);
            }
            JsonNode root = mapper.readTree(response.body());
            String text = anthropicText(root);
            if (!text.isEmpty()) {
                return new Result(text, true);
            }
            return new Result(fallback(data, "сервис вернул пустой ответ"), false);
        } catch (Exception ex) {
            // Не логируем тело запроса/ответа: в отзывах могут быть персональные данные.
            log.warn("Anthropic API request failed ({}); using rule-based report summary",
                    ex.getClass().getSimpleName());
            return new Result(fallback(data, "сервис анализа недоступен"), false);
        }
    }

    /**
     * OpenRouter использует OpenAI-совместимый chat/completions.
     * Это бесплатный демонстрационный режим; Anthropic-режим остаётся по умолчанию.
     */
    private Result analyzeOpenRouter(TourAnalysis data) {
        if (openRouterApiKey.isEmpty()) {
            return new Result(fallback(data, "ключ OPENROUTER_API_KEY не задан"), false);
        }
        try {
            String prompt = buildPrompt(data);
            ObjectNode body = mapper.createObjectNode();
            body.put("model", openRouterModel);
            body.put("max_tokens", maxTokens);
            ArrayNode messages = body.putArray("messages");
            ObjectNode system = messages.addObject();
            system.put("role", "system");
            system.put("content", SYSTEM_PROMPT);
            ObjectNode user = messages.addObject();
            user.put("role", "user");
            user.put("content", prompt);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(openRouterUrl))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + openRouterApiKey)
                    .header("HTTP-Referer", "http://localhost:8080")
                    .header("X-OpenRouter-Title", "Tut-and-Tam")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            for (int attempt = 0; attempt < 2; attempt++) {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    log.warn("OpenRouter API returned HTTP {}; using rule-based report summary", response.statusCode());
                    return new Result(fallback(data, "сервис анализа недоступен"), false);
                }
                String text = openAiCompatibleText(mapper.readTree(response.body()));
                if (!text.isEmpty()) {
                    return new Result(text, true);
                }
                // Бесплатный авто-роутер иногда выбирает reasoning-модель с пустым content.
                // Один повторный запрос обычно попадает на другую бесплатную модель.
                if (attempt == 0) {
                    log.info("OpenRouter returned empty content; retrying once");
                }
            }
            return new Result(fallback(data, "сервис вернул пустой ответ"), false);
        } catch (Exception ex) {
            log.warn("OpenRouter API request failed ({}); using rule-based report summary",
                    ex.getClass().getSimpleName());
            return new Result(fallback(data, "сервис анализа недоступен"), false);
        }
    }

    private String anthropicText(JsonNode root) {
        JsonNode content = root.path("content");
        if (content.isArray() && !content.isEmpty()) {
            return content.get(0).path("text").asText("").trim();
        }
        return "";
    }

    private String openAiCompatibleText(JsonNode root) {
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            return "";
        }
        JsonNode content = choices.get(0).path("message").path("content");
        if (content.isTextual()) {
            return content.asText("").trim();
        }
        if (content.isArray()) {
            StringBuilder text = new StringBuilder();
            for (JsonNode part : content) {
                String value = part.path("text").asText("");
                if (!value.isBlank()) {
                    if (!text.isEmpty()) {
                        text.append('\n');
                    }
                    text.append(value);
                }
            }
            return text.toString().trim();
        }
        return "";
    }

    private String buildPrompt(TourAnalysis data) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Тур: ").append(data.tourName()).append('\n');
        if (data.direction() != null) {
            prompt.append("Направление: ").append(data.direction()).append('\n');
        }
        prompt.append("Даты: ").append(format(data.startDate())).append(" — ")
                .append(format(data.finishDate())).append('\n');
        prompt.append("Мероприятия:\n");
        for (EventInfo event : data.events()) {
            prompt.append("- ").append(event.name()).append(" | ")
                    .append(format(event.when())).append(" | ").append(event.status()).append('\n');
        }
        prompt.append("Итого: пройдено ").append(data.done())
                .append(", просрочено ").append(data.missed())
                .append(", в плане ").append(data.planned())
                .append(", отменено ").append(data.cancelled()).append(".\n");
        prompt.append("Средняя оценка: ").append(String.format(Locale.US, "%.2f", data.averageRating()))
                .append(", отзывов: ").append(data.reviewCount()).append(".\n");
        if (!data.reviews().isEmpty()) {
            prompt.append("Обезличенные отзывы:\n");
            data.reviews().stream().limit(20).forEach(review -> prompt.append("- ").append(review).append('\n'));
        }
        prompt.append("Сформируй анализ по системной инструкции.");
        return prompt.toString();
    }

    private String fallback(TourAnalysis data, String reason) {
        int total = data.events().size();
        int donePercent = total == 0 ? 0 : (int) Math.round(data.done() * 100.0 / total);
        int missedPercent = total == 0 ? 0 : (int) Math.round(data.missed() * 100.0 / total);
        return "ИИ-анализ недоступен (" + reason + ").\n"
                + "Сводка по правилам: мероприятий — " + total
                + ", пройдено — " + data.done() + " (" + donePercent + "%)"
                + ", просрочено — " + data.missed() + " (" + missedPercent + "%)"
                + ", в плане — " + data.planned()
                + ", отменено — " + data.cancelled() + ".\n"
                + "Средняя оценка — " + String.format(Locale.US, "%.2f", data.averageRating())
                + ", отзывов — " + data.reviewCount() + ".";
    }

    private String format(Instant value) {
        return value == null ? "—"
                : value.atZone(ZoneId.systemDefault()).format(DATE_TIME);
    }

    /** Убираем явные контакты из свободного текста отзывов перед отправкой во внешний API. */
    public static String anonymize(String text) {
        if (text == null) {
            return "";
        }
        String value = text
                .replaceAll("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}", "[email]")
                .replaceAll("\\+?\\d[\\d\\s()\\-]{7,}\\d", "[телефон]")
                .replaceAll("@[A-Za-z0-9_]{3,}", "[аккаунт]")
                // Простая защита от ФИО в свободном тексте отзыва.
                .replaceAll("\\b[А-ЯЁ][а-яё]+\\s+[А-ЯЁ][а-яё]+(?:\\s+[А-ЯЁ][а-яё]+)?\\b", "[имя]")
                .replaceAll("\\s+", " ")
                .trim();
        return value.length() <= 300 ? value : value.substring(0, 297) + "…";
    }
}
