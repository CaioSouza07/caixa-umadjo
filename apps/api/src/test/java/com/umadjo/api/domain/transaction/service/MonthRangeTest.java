package com.umadjo.api.domain.transaction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.umadjo.api.infra.exception.exceptions.InvalidPeriodException;
import com.umadjo.api.infra.time.TimeConfig;

class MonthRangeTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-20T15:00:00Z"), TimeConfig.ZONE);

    private static final String FORMAT = "Período inválido. Use o formato AAAA-MM.";

    private void assertInvalid(String from, String to, String message) {
        assertThatThrownBy(() -> MonthRange.parse(from, to, CLOCK))
                .as(from + " a " + to)
                .isInstanceOf(InvalidPeriodException.class)
                .hasMessage(message);
    }

    @Test
    @DisplayName("período válido vira datas do primeiro ao último dia")
    void valid() {
        MonthRange range = MonthRange.parse("2026-02", "2026-11", CLOCK);

        assertThat(range.from()).isEqualTo(YearMonth.of(2026, 2));
        assertThat(range.to()).isEqualTo(YearMonth.of(2026, 11));
        assertThat(range.startDate()).isEqualTo(LocalDate.of(2026, 2, 1));
        assertThat(range.endDate()).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(range.isSingleMonth()).isFalse();
        assertThat(MonthRange.parse("2026-11", "2026-11", CLOCK).isSingleMonth()).isTrue();
    }

    @Test
    @DisplayName("formato inválido, mês fora de 01-12 ou mês ausente")
    void invalidFormat() {
        assertInvalid("2026-1", "2026-11", FORMAT);
        assertInvalid("2026/01", "2026-11", FORMAT);
        assertInvalid("2026-13", "2026-11", FORMAT);
        assertInvalid("2026-00", "2026-11", FORMAT);
        assertInvalid("2026-01-01", "2026-11", FORMAT);
        assertInvalid("abc", "2026-11", FORMAT);
        assertInvalid(null, "2026-11", FORMAT);
        assertInvalid("2026-01", "", FORMAT);
    }

    @Test
    @DisplayName("mês inicial depois do final")
    void fromAfterTo() {
        assertInvalid("2026-11", "2026-10", "O mês inicial precisa vir antes do mês final.");
    }

    @Test
    @DisplayName("mês final depois do mês atual")
    void futureMonth() {
        assertInvalid("2026-11", "2026-12", "O período não pode passar do mês atual.");
    }

    @Test
    @DisplayName("mês atual segue o fuso de São Paulo, não o UTC")
    void currentMonthUsesSaoPauloZone() {
        Clock lastNightOfNovember = Clock.fixed(Instant.parse("2026-12-01T02:00:00Z"), TimeConfig.ZONE);

        assertThat(MonthRange.parse("2026-11", "2026-11", lastNightOfNovember).to()).isEqualTo(YearMonth.of(2026, 11));
        assertThatThrownBy(() -> MonthRange.parse("2026-12", "2026-12", lastNightOfNovember))
                .hasMessage("O período não pode passar do mês atual.");
    }

    @Test
    @DisplayName("até 36 meses é aceito; 37 é recusado")
    void maxMonths() {
        assertThat(MonthRange.parse("2023-12", "2026-11", CLOCK).from()).isEqualTo(YearMonth.of(2023, 12));
        assertInvalid("2023-11", "2026-11", "O período pode ter no máximo 36 meses.");
    }

    @Test
    @DisplayName("parseOptional: sem os dois meses não filtra; só um deles é inválido")
    void optional() {
        assertThat(MonthRange.parseOptional(null, null, CLOCK)).isNull();
        assertThat(MonthRange.parseOptional(" ", "", CLOCK)).isNull();
        assertThatThrownBy(() -> MonthRange.parseOptional("2026-01", null, CLOCK)).hasMessage(FORMAT);
        assertThatThrownBy(() -> MonthRange.parseOptional(null, "2026-01", CLOCK)).hasMessage(FORMAT);
        assertThat(MonthRange.parseOptional("2026-01", "2026-02", CLOCK)).isEqualTo(
                new MonthRange(YearMonth.of(2026, 1), YearMonth.of(2026, 2)));
    }
}
