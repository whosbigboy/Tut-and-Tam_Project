package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FieldRulesTest {

    private static final ZoneId ZONE = FieldRules.BUSINESS_ZONE;

    @Test
    void personNameAcceptsLettersSpaceAndHyphen() {
        assertEquals("Анна-Мария Иванова", FieldRules.personName("  Анна-Мария   Иванова ", "ФИО"));
        assertEquals("John Smith", FieldRules.personName("John Smith", "ФИО"));
        assertThrows(BadRequestException.class, () -> FieldRules.personName("Иван123", "ФИО"));
        assertThrows(BadRequestException.class, () -> FieldRules.personName("И", "ФИО"));
        assertThrows(BadRequestException.class,
                () -> FieldRules.personName("Оченьдлинноеимя".repeat(4), "ФИО"));
    }

    @Test
    void phoneIsStoredAsElevenDigitsStartingWithSeven() {
        assertEquals("79123456789", FieldRules.optionalPhone("+7 (912) 345-67-89"));
        assertEquals("79123456789", FieldRules.optionalPhone("89123456789"));
        assertEquals("79123456789", FieldRules.optionalPhone("9123456789"));
        assertNull(FieldRules.optionalPhone("  "));
        assertThrows(BadRequestException.class, () -> FieldRules.optionalPhone("+7 (912) 345"));
        assertThrows(BadRequestException.class, () -> FieldRules.optionalPhone("91234abcde"));
    }

    @Test
    void emailIsLowercasedAndValidated() {
        assertEquals("user@example.com", FieldRules.optionalEmail(" User@Example.COM".trim()));
        assertNull(FieldRules.optionalEmail(null));
        assertThrows(BadRequestException.class, () -> FieldRules.optionalEmail("user@example"));
        assertThrows(BadRequestException.class, () -> FieldRules.optionalEmail("user name@example.com"));
    }

    @Test
    void tripDatesRespectTodayAndFourteenDays() {
        Instant today = LocalDate.now(ZONE).atStartOfDay(ZONE).toInstant();
        FieldRules.tripPeriod(today, today.plusSeconds(14 * 86_400), false);
        assertThrows(BadRequestException.class,
                () -> FieldRules.tripPeriod(today.minusSeconds(86_400), today, false));
        assertThrows(BadRequestException.class,
                () -> FieldRules.tripPeriod(today, today.plusSeconds(15 * 86_400), false));
        assertThrows(BadRequestException.class,
                () -> FieldRules.tripPeriod(today.plusSeconds(2 * 86_400), today, false));
        // Редактирование уже начавшегося тура разрешено
        FieldRules.tripPeriod(today.minusSeconds(86_400), today, true);
    }

    @Test
    void priceAndCapacityAreBounded() {
        assertEquals(new BigDecimal("1000"), FieldRules.price(new BigDecimal("1000")));
        assertThrows(BadRequestException.class, () -> FieldRules.price(new BigDecimal("999")));
        assertThrows(BadRequestException.class, () -> FieldRules.price(new BigDecimal("10000001")));
        assertThrows(BadRequestException.class, () -> FieldRules.price(null));

        assertEquals(1, FieldRules.boundedInt(1, 1, 10, "Количество туристов"));
        assertEquals(10, FieldRules.boundedInt(10, 1, 10, "Количество туристов"));
        assertThrows(BadRequestException.class, () -> FieldRules.boundedInt(0, 1, 10, "Количество туристов"));
        assertThrows(BadRequestException.class, () -> FieldRules.boundedInt(11, 1, 10, "Количество туристов"));
    }

    @Test
    void journalFinishCannotPrecedeStart() {
        Instant start = Instant.parse("2027-01-10T09:00:00Z");
        FieldRules.journalPeriod(start, start.plusSeconds(3600));
        FieldRules.journalPeriod(start, null);
        assertThrows(BadRequestException.class, () -> FieldRules.journalPeriod(start, start.minusSeconds(60)));
        assertThrows(BadRequestException.class,
                () -> FieldRules.journalPeriod(start, start.plusSeconds(15 * 86_400)));
    }
}
