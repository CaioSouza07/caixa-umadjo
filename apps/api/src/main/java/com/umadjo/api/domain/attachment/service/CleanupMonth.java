package com.umadjo.api.domain.attachment.service;

import java.time.Clock;
import java.time.YearMonth;
import java.util.regex.Pattern;

import com.umadjo.api.infra.exception.exceptions.InvalidFieldException;

public final class CleanupMonth {

    public static final String FIELD = "until";
    public static final String INVALID = "Informe o mês no formato AAAA-MM.";
    public static final String NOT_PAST = "Escolha até o mês passado. Os comprovantes do mês atual não podem ser limpos.";
    public static final String NOTHING_TO_CLEAN = "Não há anexos até esse mês.";

    private static final Pattern FORMAT = Pattern.compile("\\d{4}-\\d{2}");

    private CleanupMonth() {
    }

    public static YearMonth parseUntil(String value, Clock clock) {
        String trimmed = value == null ? "" : value.strip();
        if (!FORMAT.matcher(trimmed).matches()) {
            throw new InvalidFieldException(FIELD, INVALID);
        }
        int month = Integer.parseInt(trimmed.substring(5));
        if (month < 1 || month > 12) {
            throw new InvalidFieldException(FIELD, INVALID);
        }
        YearMonth until = YearMonth.of(Integer.parseInt(trimmed.substring(0, 4)), month);
        if (!until.isBefore(YearMonth.now(clock))) {
            throw new InvalidFieldException(FIELD, NOT_PAST);
        }
        return until;
    }
}
