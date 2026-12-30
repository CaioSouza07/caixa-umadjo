package com.umadjo.api.domain.attachment.backup;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BackupFormatTest {

    @Test
    @DisplayName("valores: 1234,56 no CSV e R$ 1.234,56 no PDF, com sinal")
    void money() {
        assertThat(BackupFormat.decimal(123456)).isEqualTo("1234,56");
        assertThat(BackupFormat.decimal(5)).isEqualTo("0,05");
        assertThat(BackupFormat.decimal(999999999)).isEqualTo("9999999,99");
        assertThat(BackupFormat.brl(123456)).isEqualTo("R$ 1.234,56");
        assertThat(BackupFormat.brl(999999999)).isEqualTo("R$ 9.999.999,99");
        assertThat(BackupFormat.brl(0)).isEqualTo("R$ 0,00");
        assertThat(BackupFormat.brl(-1500)).isEqualTo("- R$ 15,00");
        assertThat(BackupFormat.signedBrl(-1500)).isEqualTo("- R$ 15,00");
        assertThat(BackupFormat.signedBrl(1500)).isEqualTo("+ R$ 15,00");
    }

    @Test
    @DisplayName("datas e período por extenso, como na tela Relatório")
    void dates() {
        assertThat(BackupFormat.date(LocalDate.of(2026, 3, 5))).isEqualTo("05/03/2026");
        assertThat(BackupFormat.monthRow(YearMonth.of(2026, 3))).isEqualTo("Março 2026");
        assertThat(BackupFormat.periodLong(YearMonth.of(2025, 12), YearMonth.of(2026, 5))).isEqualTo("dezembro de 2025 a maio de 2026");
        assertThat(BackupFormat.periodLong(YearMonth.of(2026, 5), YearMonth.of(2026, 5))).isEqualTo("maio de 2026");
    }
}
