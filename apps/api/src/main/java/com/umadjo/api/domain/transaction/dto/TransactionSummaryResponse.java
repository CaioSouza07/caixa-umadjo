package com.umadjo.api.domain.transaction.dto;

import java.util.List;

public record TransactionSummaryResponse(
    String from,
    String to,
    long currentBalanceCents,
    PeriodSummary period,
    List<MonthSummary> months,
    List<WeekSummary> weeks
) {

    public record PeriodSummary(
        long openingBalanceCents,
        long inCents,
        long outCents,
        long cantinaCents,
        long closingBalanceCents,
        long count
    ) {}

    public record MonthSummary(
        String month,
        long inCents,
        long outCents,
        long resultCents,
        long closingBalanceCents
    ) {}

    public record WeekSummary(
        int week,
        int startDay,
        int endDay,
        long inCents,
        long outCents
    ) {}
}
