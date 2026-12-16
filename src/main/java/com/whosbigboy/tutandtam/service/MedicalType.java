package com.whosbigboy.tutandtam.service;

import java.util.Arrays;
import java.util.List;

/** Уровень здоровья туриста. Единый справочник для менеджера, публичной анкеты и сервера. */
public enum MedicalType {
    NOT_SPECIFIED(0, "Не указано"),
    RESTRICTIONS(1, "Ограничения"),
    SUPERVISION(2, "Требуется контроль"),
    CHRONIC(3, "Хроническое заболевание");

    private final int code;
    private final String label;

    MedicalType(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() {
        return code;
    }

    public String label() {
        return label;
    }

    public static boolean isValid(Integer code) {
        return code != null && Arrays.stream(values()).anyMatch(value -> value.code == code);
    }

    public static String labelOf(Integer code) {
        return Arrays.stream(values()).filter(value -> value.code == code)
                .map(MedicalType::label).findFirst().orElse("—");
    }

    public static List<Option> options() {
        return Arrays.stream(values()).map(value -> new Option(value.code, value.label)).toList();
    }

    public record Option(int code, String label) {
    }
}
