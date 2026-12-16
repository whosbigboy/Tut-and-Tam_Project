package com.whosbigboy.tutandtam.service;

/** Статусы договора-заявки и их человекочитаемые названия. */
public enum ContractStatus {
    CREATED("Создан"),
    PENDING_PAYMENT("Ожидает оплаты"),
    PAID("Оплачен"),
    CANCELLED("Отменён");

    private final String label;

    ContractStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static ContractStatus from(String value) {
        if (value == null) {
            return CREATED;
        }
        for (ContractStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("Неизвестный статус договора: " + value);
    }

    public static String labelOf(String value) {
        if (value == null) {
            return "Создан";
        }
        for (ContractStatus status : values()) {
            if (status.name().equals(value)) {
                return status.label;
            }
        }
        return value;
    }
}
