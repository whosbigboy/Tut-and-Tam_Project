package com.whosbigboy.tutandtam.service;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AiAnalysisServiceTest {

    @Test
    void fallsBackWhenApiKeyIsNotConfigured() {
        AiAnalysisService service = new AiAnalysisService("", "model", "http://localhost:1", Duration.ofSeconds(1), 100);
        AiAnalysisService.Result result = service.analyze(new AiAnalysisService.TourAnalysis(
                "Алтай", "Горы", Instant.parse("2026-05-01T00:00:00Z"),
                Instant.parse("2026-05-05T00:00:00Z"),
                List.of(new AiAnalysisService.EventInfo("Треккинг", Instant.parse("2026-05-02T08:00:00Z"), "Пройдено")),
                1, 0, 0, 0, 4.5, 1,
                List.of("Отличная поездка")));

        assertThat(result.generatedByAi()).isFalse();
        assertThat(result.text()).contains("ИИ-анализ недоступен", "пройдено — 1", "4.50");
    }

    @Test
    void callsAnthropicAndReadsTextBlock() throws Exception {
        AtomicReference<String> requestBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/messages", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = "{\"content\":[{\"type\":\"text\",\"text\":\"Итоги тура\"}]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(response);
            }
        });
        server.start();
        try {
            AiAnalysisService service = new AiAnalysisService("test-key", "test-model",
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/messages",
                    Duration.ofSeconds(5), 100);
            AiAnalysisService.Result result = service.analyze(new AiAnalysisService.TourAnalysis(
                    "Алтай", "Горы", Instant.parse("2026-05-01T00:00:00Z"),
                    Instant.parse("2026-05-05T00:00:00Z"),
                    List.of(new AiAnalysisService.EventInfo("Треккинг",
                            Instant.parse("2026-05-02T08:00:00Z"), "Пройдено")),
                    1, 0, 0, 0, 4.5, 0, List.of()));

            assertThat(result.generatedByAi()).isTrue();
            assertThat(result.text()).isEqualTo("Итоги тура");
            assertThat(requestBody.get()).contains("\"model\":\"test-model\"", "Треккинг", "Пройдено")
                    .doesNotContain("test-key");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void callsOpenRouterChatCompletionsWithBearerKey() throws Exception {
        AtomicReference<String> requestBody = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] response = "{\"choices\":[{\"message\":{\"content\":\"Итоги OpenRouter\"}}]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(response);
            }
        });
        server.start();
        try {
            AiAnalysisService service = new AiAnalysisService("", "claude-sonnet-4-5",
                    "https://api.anthropic.com/v1/messages", Duration.ofSeconds(5), 100,
                    "openrouter",
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/chat/completions",
                    "openrouter/free", "sk-or-test");
            AiAnalysisService.Result result = service.analyze(new AiAnalysisService.TourAnalysis(
                    "Алтай", "Горы", Instant.parse("2026-05-01T00:00:00Z"),
                    Instant.parse("2026-05-05T00:00:00Z"),
                    List.of(new AiAnalysisService.EventInfo("Треккинг",
                            Instant.parse("2026-05-02T08:00:00Z"), "Пройдено")),
                    1, 0, 0, 0, 4.5, 0, List.of()));

            assertThat(result.generatedByAi()).isTrue();
            assertThat(result.text()).isEqualTo("Итоги OpenRouter");
            assertThat(authorization.get()).isEqualTo("Bearer sk-or-test");
            assertThat(requestBody.get()).contains("\"model\":\"openrouter/free\"", "\"role\":\"system\"")
                    .doesNotContain("sk-or-test");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void fallsBackWhenOpenRouterKeyIsNotConfigured() {
        AiAnalysisService service = new AiAnalysisService("", "claude-sonnet-4-5",
                "https://api.anthropic.com/v1/messages", Duration.ofSeconds(1), 100,
                "openrouter", "http://localhost:1/chat/completions", "openrouter/free", "");
        AiAnalysisService.Result result = service.analyze(new AiAnalysisService.TourAnalysis(
                "Алтай", null, null, null, List.of(), 0, 0, 0, 0, 0, 0, List.of()));

        assertThat(result.generatedByAi()).isFalse();
        assertThat(result.text()).contains("OPENROUTER_API_KEY не задан");
    }

    @Test
    void anonymizesContactsInReviews() {
        assertThat(AiAnalysisService.anonymize("Пишите на user@example.ru или +7 900 123-45-67, @manager"))
                .contains("[email]", "[телефон]", "[аккаунт]")
                .doesNotContain("user@example.ru", "123-45-67", "@manager");
    }
}
