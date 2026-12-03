package com.umadjo.api.domain.transaction.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.regex.Pattern;

import com.umadjo.api.infra.exception.exceptions.InvalidPeriodException;

public record MonthRange(YearMonth from, YearMonth to) {

    static final int MAX_MONTHS = 36;

    private static final Pattern FORMAT = Pattern.compile("\\d{4}-\\d{2}");

    public static MonthRange parse(String from, String to, Clock clock) {
        YearMonth start = parseMonth(from);
        YearMonth end = parseMonth(to);
        if (start.isAfter(end)) {
            throw new InvalidPeriodException("O mês inicial precisa vir antes do mês final.");
        }
        if (end.isAfter(YearMonth.now(clock))) {
            throw new InvalidPeriodException("O período não pode passar do mês atual.");
        }
        if (ChronoUnit.MONTHS.between(start, end) + 1 > MAX_MONTHS) {
            throw new InvalidPeriodException("O período pode ter no máximo 36 meses.");
        }
        return new MonthRange(start, end);
    }

    public static MonthRange parseOptional(String from, String to, Clock clock) {
        if (isBlank(from) && isBlank(to)) {
            return null;
        }
        return parse(from, to, clock);
    }

    public LocalDate startDate() {
        return from.atDay(1);
    }

    public LocalDate endDate() {
        return to.atEndOfMonth();
    }

    public boolean isSingleMonth() {
        return from.equals(to);
    }

    private static YearMonth parseMonth(String value) {
        if (isBlank(value) || !FORMAT.matcher(value.strip()).matches()) {
            throw invalidFormat();
        }
        int month = Integer.parseInt(value.strip().substring(5));
        if (month < 1 || month > 12) {
            throw invalidFormat();
        }
        return YearMonth.of(Integer.parseInt(value.strip().substring(0, 4)), month);
    }

    private static InvalidPeriodException invalidFormat() {
        return new InvalidPeriodException("Período inválido. Use o formato AAAA-MM.");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
