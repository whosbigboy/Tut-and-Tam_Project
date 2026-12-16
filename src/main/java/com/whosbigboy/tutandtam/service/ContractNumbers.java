package com.whosbigboy.tutandtam.service;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Единый формат номера договора: TT-2026-ABC234.
 *
 * <p>Номер не является секретом: он показывается покупателю и вводится в боте,
 * поэтому хранится в БД в открытом виде и сравнивается после нормализации.
 * Алфавит исключает неоднозначные 0/O и 1/I.</p>
 */
public final class ContractNumbers {

    public static final String PREFIX = "TT";
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int TAIL_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern CANONICAL = Pattern.compile("^([A-ZА-ЯЁ]{2,4})-?(\\d{4})-?([A-Z0-9]+)$");

    private ContractNumbers() {
    }

    public static String generate(int year) {
        StringBuilder tail = new StringBuilder(TAIL_LENGTH);
        for (int i = 0; i < TAIL_LENGTH; i++) {
            tail.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return PREFIX + "-" + year + "-" + tail;
    }

    /** trim + верхний регистр + удаление пробелов; допускает ввод без дефисов. */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim()
                .replace('\u00A0', ' ')
                .replaceAll("\\s+", "")
                .replace('–', '-')
                .replace('—', '-')
                .replace('−', '-')
                .toUpperCase(Locale.ROOT);
        Matcher matcher = CANONICAL.matcher(value);
        if (matcher.matches()) {
            return matcher.group(1) + "-" + matcher.group(2) + "-" + matcher.group(3);
        }
        return value;
    }
}
