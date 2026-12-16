package com.whosbigboy.tutandtam.service;

/**
 * Одно изменение, попавшее в уведомление участникам тура.
 * before/after — уже отформатированные значения без персональных данных.
 */
public record ProgramChange(String label, String before, String after) {

    public static ProgramChange added(String label, String value) {
        return new ProgramChange(label, null, value);
    }

    public static ProgramChange changed(String label, String before, String after) {
        return new ProgramChange(label, before, after);
    }

    public static ProgramChange removed(String label, String value) {
        return new ProgramChange(label, value, null);
    }

    public String render() {
        if (before == null && after == null) {
            return "• " + label;
        }
        if (before == null) {
            return "• " + label + ": " + after;
        }
        if (after == null) {
            return "• " + label + ": было " + before;
        }
        return "• " + label + ": " + before + " → " + after;
    }
}
