package com.umadjo.api.domain.attachment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.umadjo.api.infra.exception.exceptions.InvalidFieldException;
import com.umadjo.api.infra.time.TimeConfig;

class CleanupInputsTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-01T02:30:00Z"), TimeConfig.ZONE);

    @Test
    @DisplayName("until: mês passado ou antes é aceito (mês atual de São Paulo, que às 23h30 de 31/05 ainda é maio)")
    void validUntil() {
        assertThat(CleanupMonth.parseUntil("2026-04", CLOCK)).isEqualTo(YearMonth.of(2026, 4));
        assertThat(CleanupMonth.parseUntil(" 2025-12 ", CLOCK)).isEqualTo(YearMonth.of(2025, 12));
    }

    @Test
    @DisplayName("until no mês atual ou depois: 400 em until com a mensagem do mês passado")
    void currentOrFuture() {
        for (String until : new String[] { "2026-05", "2026-06", "2027-01" }) {
            assertThatThrownBy(() -> CleanupMonth.parseUntil(until, CLOCK))
                    .as(until)
                    .isInstanceOfSatisfying(InvalidFieldException.class, ex -> {
                        assertThat(ex.getField()).isEqualTo("until");
                        assertThat(ex.getMessage()).isEqualTo("Escolha até o mês passado. Os comprovantes do mês atual não podem ser limpos.");
                    });
        }
    }

    @Test
    @DisplayName("until ausente ou malformado: 400 em until")
    void invalidUntil() {
        for (String until : new String[] { null, "", "  ", "2026-13", "2026-00", "2026-5", "05/2026", "abcd-ef", "2026-05-01" }) {
            assertThatThrownBy(() -> CleanupMonth.parseUntil(until, CLOCK))
                    .as(String.valueOf(until))
                    .isInstanceOfSatisfying(InvalidFieldException.class, ex -> {
                        assertThat(ex.getField()).isEqualTo("until");
                        assertThat(ex.getMessage()).isEqualTo("Informe o mês no formato AAAA-MM.");
                    });
        }
    }

    @Test
    @DisplayName("confirmação: sem diferenciar maiúsculas, acentos e espaços extras (inclusive NBSP)")
    void confirmation() {
        for (String value : new String[] { "LIMPAR ANEXOS", "limpar anexos", "  Limpar   Anexos ", "límpár anéxos", "LIMPAR\u00A0ANEXOS",
                "limpar\tanexos" }) {
            assertThat(CleanupConfirmation.matches(value)).as(value).isTrue();
        }
        for (String value : new String[] { null, "", "LIMPAR", "LIMPARANEXOS", "LIMPAR ANEXO", "limpar anexos já" }) {
            assertThat(CleanupConfirmation.matches(value)).as(String.valueOf(value)).isFalse();
        }
    }
}
