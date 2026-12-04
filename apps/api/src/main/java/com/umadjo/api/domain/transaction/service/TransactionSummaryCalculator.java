package com.umadjo.api.domain.transaction.service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.MonthSummary;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.PeriodSummary;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.WeekSummary;
import com.umadjo.api.domain.transaction.repository.DailyTotals;
import com.umadjo.api.domain.transaction.repository.MonthlyTotals;

public final class TransactionSummaryCalculator {

    private static final int[] WEEK_START_DAYS = { 1, 8, 15, 22 };

    private TransactionSummaryCalculator() {
    }

    public static TransactionSummaryResponse calculate(MonthRange range, long openingBalanceCents, long currentBalanceCents,
            List<MonthlyTotals> monthlyTotals, List<DailyTotals> dailyTotals) {
        Map<YearMonth, MonthlyTotals> byMonth = monthlyTotals.stream()
                .collect(Collectors.toMap(totals -> YearMonth.of(totals.getYear(), totals.getMonth()), Function.identity()));

        List<MonthSummary> months = new ArrayList<>();
        long balance = openingBalanceCents;
        long inCents = 0;
        long outCents = 0;
        long cantinaCents = 0;
        long count = 0;
        for (YearMonth month = range.from(); !month.isAfter(range.to()); month = month.plusMonths(1)) {
            MonthlyTotals totals = byMonth.get(month);
            long monthIn = totals == null ? 0 : totals.getInCents();
            long monthOut = totals == null ? 0 : totals.getOutCents();
            if (totals != null) {
                cantinaCents += totals.getCantinaCents();
                count += totals.getCount();
            }
            inCents += monthIn;
            outCents += monthOut;
            balance += monthIn - monthOut;
            months.add(new MonthSummary(month.toString(), monthIn, monthOut, monthIn - monthOut, balance));
        }

        PeriodSummary period = new PeriodSummary(openingBalanceCents, inCents, outCents, cantinaCents,
                openingBalanceCents + inCents - outCents, count);
        List<WeekSummary> weeks = range.isSingleMonth() ? weeks(range.from(), dailyTotals) : List.of();

        return new TransactionSummaryResponse(range.from().toString(), range.to().toString(), currentBalanceCents,
                period, months, weeks);
    }

    static List<WeekSummary> weeks(YearMonth month, List<DailyTotals> dailyTotals) {
        List<WeekSummary> weeks = new ArrayList<>();
        for (int index = 0; index < WEEK_START_DAYS.length; index++) {
            int startDay = WEEK_START_DAYS[index];
            int endDay = index + 1 < WEEK_START_DAYS.length ? WEEK_START_DAYS[index + 1] - 1 : month.lengthOfMonth();
            long inCents = 0;
            long outCents = 0;
            for (DailyTotals day : dailyTotals) {
                if (day.getDay() >= startDay && day.getDay() <= endDay) {
                    inCents += day.getInCents();
                    outCents += day.getOutCents();
                }
            }
            weeks.add(new WeekSummary(index + 1, startDay, endDay, inCents, outCents));
        }
        return weeks;
    }
}
