package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.Contract;
import com.whosbigboy.tutandtam.entity.Tour;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Единые тексты уведомлений по договору (используются и при отправке, и при /start). */
final class ContractNotificationText {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private ContractNotificationText() {
    }

    static String created(Contract contract, Tour tour) {
        return "<b>Договор оформлен</b>\n\n"
                + "Номер договора: <code>" + escape(contract.getNumber()) + "</code>\n"
                + "Тур: " + escape(tour == null ? "—" : tour.getName()) + "\n"
                + "Даты: " + dates(tour) + "\n"
                + "Туристов: " + contract.getTouristsCount() + "\n"
                + "Сумма: " + contract.getTotalPrice() + " ₽\n\n"
                + "Как войти в Telegram-бота: нажмите /start → «Авторизация» → «Я турист» → "
                + "пришлите номер договора и выберите своё имя. "
                + "Либо откройте сайт и войдите по этому же номеру.";
    }

    static String paid(Contract contract, Tour tour) {
        return "<b>Оплата прошла</b>\n\n"
                + "Договор: <code>" + escape(contract.getNumber()) + "</code>\n"
                + "Тур: " + escape(tour == null ? "—" : tour.getName()) + "\n"
                + "Даты: " + dates(tour) + "\n"
                + "Туристов: " + contract.getTouristsCount() + "\n"
                + "Сумма: " + contract.getTotalPrice() + " ₽";
    }

    static String subject(Contract contract, String kind) {
        return ("CONTRACT_CREATED".equals(kind) ? "Договор " : "Оплата по договору ")
                + contract.getNumber();
    }

    private static String dates(Tour tour) {
        if (tour == null) {
            return "—";
        }
        ZoneId zone = TourTimezones.zone(tour);
        String start = tour.getStartDate() == null ? "—" : DATE.format(tour.getStartDate().atZone(zone));
        String finish = tour.getFinishDate() == null ? "—" : DATE.format(tour.getFinishDate().atZone(zone));
        return start + " — " + finish;
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
