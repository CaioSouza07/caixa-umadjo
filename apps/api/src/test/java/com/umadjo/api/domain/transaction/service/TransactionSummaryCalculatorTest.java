package com.umadjo.api.domain.transaction.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.MonthSummary;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.PeriodSummary;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.WeekSummary;
import com.umadjo.api.domain.transaction.repository.DailyTotals;
import com.umadjo.api.domain.transaction.repository.MonthlyTotals;

class TransactionSummaryCalculatorTest {

    record Month(int getYear, int getMonth, long getInCents, long getOutCents, long getCantinaCents, long getCount)
            implements MonthlyTotals {}

    record Day(int getDay, long getInCents, long getOutCents) implements DailyTotals {}

    private static MonthRange range(String from, String to) {
        return new MonthRange(YearMonth.parse(from), YearMonth.parse(to));
    }

    @Test
    @DisplayName("um item por mês, inclusive sem movimento, com o saldo no fim de cada mês")
    void monthsIncludingEmpty() {
        var monthly = List.<MonthlyTotals>of(
                new Month(2026, 9, 50000, 20000, 10000, 4),
                new Month(2026, 11, 30000, 45000, 0, 3));

        var summary = TransactionSummaryCalculator.calculate(range("2026-09", "2026-11"), 10000, 999, monthly, List.of());

        assertThat(summary.from()).isEqualTo("2026-09");
        assertThat(summary.to()).isEqualTo("2026-11");
        assertThat(summary.currentBalanceCents()).isEqualTo(999);
        assertThat(summary.months()).containsExactly(
                new MonthSummary("2026-09", 50000, 20000, 30000, 40000),
                new MonthSummary("2026-10", 0, 0, 0, 40000),
                new MonthSummary("2026-11", 30000, 45000, -15000, 25000));
        assertThat(summary.period()).isEqualTo(new PeriodSummary(10000, 80000, 65000, 10000, 25000, 7));
        assertThat(summary.weeks()).isEmpty();
    }

    @Test
    @DisplayName("período sem nenhum lançamento: tudo zerado e o saldo de abertura se mantém")
    void emptyPeriod() {
        var summary = TransactionSummaryCalculator.calculate(range("2025-12", "2026-01"), -5000, -5000, List.of(), List.of());

        assertThat(summary.months()).containsExactly(
                new MonthSummary("2025-12", 0, 0, 0, -5000),
                new MonthSummary("2026-01", 0, 0, 0, -5000));
        assertThat(summary.period()).isEqualTo(new PeriodSummary(-5000, 0, 0, 0, -5000, 0));
    }

    @Test
    @DisplayName("mês único: sempre 4 semanas, a última indo do dia 22 ao fim do mês")
    void weeksSingleMonth() {
        var daily = List.<DailyTotals>of(
                new Day(1, 1000, 0),
                new Day(7, 500, 200),
                new Day(8, 0, 300),
                new Day(21, 700, 0),
                new Day(22, 100, 0),
                new Day(30, 0, 50));

        var summary = TransactionSummaryCalculator.calculate(range("2026-11", "2026-11"), 0, 0,
                List.of(new Month(2026, 11, 2300, 550, 0, 6)), daily);

        assertThat(summary.weeks()).containsExactly(
                new WeekSummary(1, 1, 7, 1500, 200),
                new WeekSummary(2, 8, 14, 0, 300),
                new WeekSummary(3, 15, 21, 700, 0),
                new WeekSummary(4, 22, 30, 100, 50));
    }

    @Test
    @DisplayName("última semana acompanha o tamanho do mês: fevereiro comum e bissexto, e meses de 31 dias")
    void lastWeekEndsAtEndOfMonth() {
        assertThat(TransactionSummaryCalculator.weeks(YearMonth.of(2026, 2), List.of()).get(3).endDay()).isEqualTo(28);
        assertThat(TransactionSummaryCalculator.weeks(YearMonth.of(2028, 2), List.of()).get(3).endDay()).isEqualTo(29);
        assertThat(TransactionSummaryCalculator.weeks(YearMonth.of(2026, 10), List.of()).get(3).endDay()).isEqualTo(31);
    }

    @Test
    @DisplayName("mês único sem movimento: 4 semanas zeradas")
    void emptyWeeks() {
        var summary = TransactionSummaryCalculator.calculate(range("2026-11", "2026-11"), 0, 0, List.of(), List.of());

        assertThat(summary.weeks()).extracting(WeekSummary::week).containsExactly(1, 2, 3, 4);
        assertThat(summary.weeks()).allSatisfy(week -> {
            assertThat(week.inCents()).isZero();
            assertThat(week.outCents()).isZero();
        });
    }
}
