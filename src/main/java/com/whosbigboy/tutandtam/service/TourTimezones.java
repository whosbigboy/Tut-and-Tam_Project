package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.Tour;

import java.time.DateTimeException;
import java.time.ZoneId;

/** Часовой пояс конкретного тура. Базовый пояс оператора — Самара (UTC+4), а не Москва. */
public final class TourTimezones {

    public static final String DEFAULT = "Europe/Samara";

    private TourTimezones() {
    }

    public static ZoneId zone(Tour tour) {
        return zone(tour == null ? null : tour.getTimezone());
    }

    public static ZoneId zone(String value) {
        if (value == null || value.isBlank()) {
            return ZoneId.of(DEFAULT);
        }
        try {
            return ZoneId.of(value.trim());
        } catch (DateTimeException ex) {
            return ZoneId.of(DEFAULT);
        }
    }

    public static boolean isValid(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        try {
            ZoneId.of(value.trim());
            return true;
        } catch (DateTimeException ex) {
            return false;
        }
    }

    public static String normalize(String value) {
        return zone(value).getId();
    }
}
