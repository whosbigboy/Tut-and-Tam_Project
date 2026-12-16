package com.whosbigboy.tutandtam.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/**
 * Единая точка отправки уведомлений в Telegram-бот (и через него — в почтовый сервис).
 * Если адрес бота не задан или бот недоступен, сообщение пишется в лог и не ломает бизнес-операцию.
 */
@Service
public class NotificationGateway {

    private static final Logger log = LoggerFactory.getLogger(NotificationGateway.class);

    private final String botUrl;
    private final String botSecret;
    private final HttpClient client;

    public NotificationGateway(@Value("${app.bot.url:}") String botUrl,
                               @Value("${app.bot.secret:}") String botSecret) {
        this.botUrl = botUrl == null ? "" : botUrl.trim().replaceAll("/+$", "");
        this.botSecret = botSecret == null ? "" : botSecret;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public boolean isEnabled() {
        return !botUrl.isEmpty();
    }

    public record Notification(String kind, String text, List<String> chatIds, List<String> emails, String subject) {
    }

    /** Результат доставки: HTTP-принятие и фактическое число доставленных Telegram-сообщений. */
    public record Delivery(boolean accepted, int telegram, int emails) {
    }

    /**
     * @return true, если бот принял уведомление.
     */
    public boolean send(Notification notification) {
        return sendAndReport(notification).accepted();
    }

    public Delivery sendAndReport(Notification notification) {
        int chatCount = notification.chatIds() == null ? 0 : notification.chatIds().size();
        int emailCount = notification.emails() == null ? 0 : notification.emails().size();
        if (!isEnabled()) {
            log.info("Notification [{}] bot disabled; queued in log only: chats={}, emails={}",
                    notification.kind(), chatCount, emailCount);
            return new Delivery(false, 0, 0);
        }
        log.info("Notification [{}] queued for delivery: chats={}, emails={}",
                notification.kind(), chatCount, emailCount);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(botUrl + "/api/notify"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("X-Bot-Secret", botSecret)
                    .POST(HttpRequest.BodyPublishers.ofString(toJson(notification), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                int telegram = numberField(response.body(), "telegram");
                int emails = numberField(response.body(), "emails");
                log.info("Notification [{}] delivered to {}/{} chat(s), {}/{} email(s)", notification.kind(),
                        telegram, chatCount, emails, emailCount);
                return new Delivery(true, telegram, emails);
            }
            log.warn("Notification [{}] rejected by bot: status={}", notification.kind(), response.statusCode());
            return new Delivery(false, 0, 0);
        } catch (Exception ex) {
            log.warn("Notification [{}] failed: {}", notification.kind(), ex.getClass().getSimpleName());
            return new Delivery(false, 0, 0);
        }
    }

    private int numberField(String body, String field) {
        if (body == null) {
            return 0;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\"" + field + "\"\\s*:\\s*(\\d+)")
                .matcher(body);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    private String toJson(Notification notification) {
        StringBuilder chats = new StringBuilder("[");
        if (notification.chatIds() != null) {
            for (int i = 0; i < notification.chatIds().size(); i++) {
                if (i > 0) {
                    chats.append(',');
                }
                chats.append(quote(notification.chatIds().get(i)));
            }
        }
        chats.append(']');

        StringBuilder emails = new StringBuilder("[");
        if (notification.emails() != null) {
            for (int i = 0; i < notification.emails().size(); i++) {
                if (i > 0) {
                    emails.append(',');
                }
                emails.append(quote(notification.emails().get(i)));
            }
        }
        emails.append(']');

        return "{\"kind\":" + quote(notification.kind())
                + ",\"text\":" + quote(notification.text())
                + ",\"chatIds\":" + chats
                + ",\"emails\":" + emails
                + ",\"subject\":" + quote(notification.subject())
                + "}";
    }

    private String quote(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder out = new StringBuilder(value.length() + 2).append('"');
        for (char ch : value.toCharArray()) {
            switch (ch) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        out.append(String.format("\\u%04x", (int) ch));
                    } else {
                        out.append(ch);
                    }
                }
            }
        }
        return out.append('"').toString();
    }
}
