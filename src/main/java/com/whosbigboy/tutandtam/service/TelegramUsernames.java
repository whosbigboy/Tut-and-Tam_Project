package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.exception.BadRequestException;

import java.util.Locale;
import java.util.regex.Pattern;

/** Единые правила Telegram username: без @, 5–32 символа, латиница/цифры/подчёркивание. */
public final class TelegramUsernames {

    public static final int MIN_LENGTH = 5;
    public static final int MAX_LENGTH = 32;
    private static final Pattern PATTERN = Pattern.compile("^[A-Za-z0-9_]{5,32}$");

    private TelegramUsernames() {
    }

    /** Убирает @ и пробелы, приводит к нижнему регистру (Telegram не различает регистр username). */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim().replaceAll("\\s+", "");
        while (value.startsWith("@")) {
            value = value.substring(1);
        }
        return value.toLowerCase(Locale.ROOT);
    }

    public static String require(String raw) {
        String value = normalize(raw);
        if (!PATTERN.matcher(value).matches()) {
            throw new BadRequestException(
                    "Telegram username: 5–32 символа, латиница, цифры и «_», например @ivan_petrov");
        }
        return value;
    }

    public static String optional(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return require(raw);
    }

    public static boolean isValid(String raw) {
        return PATTERN.matcher(normalize(raw)).matches();
    }
}
