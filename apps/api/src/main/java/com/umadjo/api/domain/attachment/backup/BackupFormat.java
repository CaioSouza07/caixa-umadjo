package com.umadjo.api.domain.attachment.backup;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;

final class BackupFormat {

    private static final String[] MONTHS = { "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho", "Julho", "Agosto",
            "Setembro", "Outubro", "Novembro", "Dezembro" };

    private BackupFormat() {
    }

    static String date(LocalDate date) {
        return "%02d/%02d/%04d".formatted(date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }

    static String decimal(long cents) {
        String sign = cents < 0 ? "-" : "";
        long abs = Math.abs(cents);
        return sign + (abs / 100) + "," + "%02d".formatted(abs % 100);
    }

    static String brl(long cents) {
        long abs = Math.abs(cents);
        String formatted = "R$ " + grouped(abs / 100) + "," + "%02d".formatted(abs % 100);
        return cents < 0 ? "- " + formatted : formatted;
    }

    static String signedBrl(long cents) {
        return (cents < 0 ? "- " : "+ ") + brl(Math.abs(cents));
    }

    static String monthRow(YearMonth month) {
        return MONTHS[month.getMonthValue() - 1] + " " + month.getYear();
    }

    static String periodLong(YearMonth from, YearMonth to) {
        String start = monthYearLong(from);
        return from.equals(to) ? start : start + " a " + monthYearLong(to);
    }

    private static String monthYearLong(YearMonth month) {
        return MONTHS[month.getMonthValue() - 1].toLowerCase(Locale.ROOT) + " de " + month.getYear();
    }

    private static String grouped(long value) {
        String digits = Long.toString(value);
        StringBuilder result = new StringBuilder();
        int firstGroup = digits.length() % 3 == 0 ? 3 : digits.length() % 3;
        result.append(digits, 0, firstGroup);
        for (int index = firstGroup; index < digits.length(); index += 3) {
            result.append('.').append(digits, index, index + 3);
        }
        return result.toString();
    }
}
