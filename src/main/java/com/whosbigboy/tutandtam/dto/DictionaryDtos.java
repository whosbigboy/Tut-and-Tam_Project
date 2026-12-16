package com.whosbigboy.tutandtam.dto;

import com.whosbigboy.tutandtam.service.MedicalType;

import java.util.List;

/** Публичные справочники для форм: фронт не дублирует значения enum. */
public final class DictionaryDtos {
    private DictionaryDtos() {
    }

    public record MedicalTypeOption(int code, String label) {
    }

    public record PublicDictionariesResponse(List<MedicalTypeOption> medicalTypes) {
    }

    public static PublicDictionariesResponse publicDictionaries() {
        return new PublicDictionariesResponse(MedicalType.options().stream()
                .map(option -> new MedicalTypeOption(option.code(), option.label()))
                .toList());
    }
}
