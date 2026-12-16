package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.exception.BadRequestException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.regex.Pattern;

final class FieldRules {

    static final ZoneId BUSINESS_ZONE = ZoneId.of("Europe/Samara");

    static final int NAME_MIN = 2;
    static final int NAME_MAX = 50;
    static final int PHONE_DIGITS = 10;
    static final int TRIP_MAX_DAYS = 14;
    static final BigDecimal PRICE_MIN = BigDecimal.valueOf(1000);
    static final BigDecimal PRICE_MAX = BigDecimal.valueOf(10_000_000);
    static final int CAPACITY_MIN = 1;
    static final int CAPACITY_MAX = 10;
    static final int EVENT_DURATION_MAX = 1440;

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[A-Za-zА-Яа-яЁё]{2,}$");
    private static final Pattern PERSON_NAME = Pattern.compile("^[A-Za-zА-Яа-яЁё]+(?:[ -][A-Za-zА-Яа-яЁё]+)*$");
    private static final Pattern TITLE = Pattern.compile("^[A-Za-zА-Яа-яЁё0-9№«»\"'().,+\\-:!?/ ]{2,100}$");

    private static final Pattern FIO_TOKEN = Pattern.compile("^[A-Za-zА-Яа-яЁё]+(?:['-][A-Za-zА-Яа-яЁё]+)*$");

    private FieldRules() {
    }

    static String personName(String raw, String field) {
        String value = normalizeSpaces(raw);
        if (value.length() < NAME_MIN || value.length() > NAME_MAX) {
            throw new BadRequestException(field + ": 2–3 слова (Фамилия Имя [Отчество]), каждая часть с заглавной");
        }
        String[] parts = value.split(" ");
        if (parts.length < 2 || parts.length > 3) {
            throw new BadRequestException(field + ": укажите в формате «Фамилия Имя [Отчество]» (2–3 слова)");
        }
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (!FIO_TOKEN.matcher(part).matches() || part.length() > 50) {
                throw new BadRequestException(field + ": допустимы буквы, дефис и апостроф");
            }
            if (result.length() > 0) {
                result.append(' ');
            }
            result.append(capitalizeFioToken(part));
        }
        return result.toString();
    }

    private static String capitalizeFioToken(String token) {
        StringBuilder out = new StringBuilder(token.length());
        boolean upperNext = true;
        for (int i = 0; i < token.length(); i++) {
            char ch = token.charAt(i);
            if (ch == '-' || ch == '\'') {
                out.append(ch);
                upperNext = true;
            } else if (upperNext) {
                out.append(Character.toUpperCase(ch));
                upperNext = false;
            } else {
                out.append(Character.toLowerCase(ch));
            }
        }
        return out.toString();
    }

    static String title(String raw, String field) {
        String value = normalizeSpaces(raw);
        if (!TITLE.matcher(value).matches()) {
            throw new BadRequestException(field + ": 2–100 символов, без спецсимволов");
        }
        return value;
    }

    static String optionalEmail(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        if (raw.chars().anyMatch(Character::isWhitespace)) {
            throw new BadRequestException("Почта: формат name@domain.tld, без пробелов");
        }
        String value = raw.trim().toLowerCase();
        if (value.length() > 100 || !EMAIL.matcher(value).matches()) {
            throw new BadRequestException("Почта: формат name@domain.tld, без пробелов");
        }
        return value;
    }

    static String optionalPhone(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return phoneValue(raw);
    }

    static String requiredPhone(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BadRequestException("Телефон: укажите номер, например +7 (912) 345-67-89");
        }
        return phoneValue(raw);
    }

    private static String phoneValue(String raw) {
        String digits = raw.replaceAll("[^0-9]", "");
        if (raw.replaceAll("[0-9+()\\- ]", "").length() > 0) {
            throw new BadRequestException("Телефон: только цифры, +7 (XXX) XXX-XX-XX");
        }
        if (digits.length() == 10) {
            digits = "7" + digits;
        } else if (digits.length() == 11 && digits.startsWith("8")) {
            digits = "7" + digits.substring(1);
        }
        if (digits.length() != 11 || !digits.startsWith("7")) {
            throw new BadRequestException("Телефон: укажите 11 цифр, например +7 (912) 345-67-89");
        }
        return digits;
    }

    static Instant optionalPastDate(Instant value, String field) {
        if (value == null) {
            return null;
        }
        if (value.isAfter(Instant.now())) {
            throw new BadRequestException(field + " не может быть в будущем");
        }
        if (value.isBefore(Instant.parse("1900-01-01T00:00:00Z"))) {
            throw new BadRequestException(field + " указана некорректно");
        }
        return value;
    }

    static void tripPeriod(Instant start, Instant finish, boolean allowPastStart) {
        tripPeriod(start, finish, allowPastStart, BUSINESS_ZONE);
    }

    static void tripPeriod(Instant start, Instant finish, boolean allowPastStart, ZoneId zone) {
        if (start == null) {
            throw new BadRequestException("Укажите дату начала поездки");
        }
        if (finish == null) {
            throw new BadRequestException("Укажите дату окончания поездки");
        }
        LocalDate startDay = start.atZone(zone).toLocalDate();
        LocalDate finishDay = finish.atZone(zone).toLocalDate();
        if (!allowPastStart && startDay.isBefore(LocalDate.now(zone))) {
            throw new BadRequestException("Дата начала не может быть раньше сегодняшней");
        }
        if (finishDay.isBefore(startDay)) {
            throw new BadRequestException("Дата окончания не может быть раньше даты начала");
        }
        if (ChronoUnit.DAYS.between(startDay, finishDay) > TRIP_MAX_DAYS) {
            throw new BadRequestException("Максимальная длительность поездки — " + TRIP_MAX_DAYS + " дней");
        }
    }

    static void startNotPast(Instant start) {
        if (start != null && start.atZone(BUSINESS_ZONE).toLocalDate().isBefore(LocalDate.now(BUSINESS_ZONE))) {
            throw new BadRequestException("Дата начала не может быть раньше сегодняшней");
        }
    }

    static void journalPeriod(Instant start, Instant finish) {
        if (start == null) {
            throw new BadRequestException("Укажите дату начала мероприятия");
        }
        if (finish == null) {
            return;
        }
        if (finish.isBefore(start)) {
            throw new BadRequestException("Окончание не может быть раньше начала");
        }
        if (finish.isAfter(start.plus(TRIP_MAX_DAYS, ChronoUnit.DAYS))) {
            throw new BadRequestException("Максимальная длительность — " + TRIP_MAX_DAYS + " дней");
        }
    }

    static BigDecimal price(BigDecimal value) {
        if (value == null) {
            throw new BadRequestException("Укажите бюджет поездки");
        }
        if (value.compareTo(PRICE_MIN) < 0 || value.compareTo(PRICE_MAX) > 0) {
            throw new BadRequestException("Бюджет: от 1 000 до 10 000 000 ₽");
        }
        return value;
    }

    static int boundedInt(Integer value, int min, int max, String field) {
        if (value == null) {
            throw new BadRequestException("Укажите " + field);
        }
        if (value < min || value > max) {
            throw new BadRequestException(field + ": от " + min + " до " + max);
        }
        return value;
    }

    static String normalizeSpaces(String raw) {
        return raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
    }
}
