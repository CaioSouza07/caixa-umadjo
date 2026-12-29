package com.umadjo.api.domain.canteen.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.umadjo.api.domain.canteen.entity.Canteen;
import com.umadjo.api.domain.canteen.entity.Debtor;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.mapper.DescriptionNormalizer;

class CanteenDescriptionsTest {

    @Test
    @DisplayName("descrições dos lançamentos gerados no formato da issue")
    void formats() {
        assertThat(CanteenDescriptions.canteen("Culto de jovens")).isEqualTo("Cantina — Culto de jovens");
        assertThat(CanteenDescriptions.fiadoPaid("Júlia Ramos", "Culto de jovens", LocalDate.of(2026, 11, 16)))
                .isEqualTo("Fiado pago — Júlia Ramos (Culto de jovens · 16/11/2026)");
        assertThat(CanteenDescriptions.fiadosPaid("Pedro Henrique", 3)).isEqualTo("Fiado pago — Pedro Henrique (3 fiados)");
    }

    @Test
    @DisplayName("caso máximo (nome e evento com 80 caracteres) cabe na coluna de descrição, sem cortar")
    void longestDescriptionFits() {
        String name = "N".repeat(Debtor.NAME_MAX_LENGTH);
        String event = "E".repeat(Canteen.NAME_MAX_LENGTH);
        String longest = CanteenDescriptions.fiadoPaid(name, event, LocalDate.of(2026, 12, 31));

        assertThat(longest).hasSize(189);
        assertThat(longest).endsWith(event + " · 31/12/2026)");
        assertThat(DescriptionNormalizer.normalize(longest)).isEqualTo(longest);
        assertThat(DescriptionNormalizer.toSearchKey(longest)).hasSize(189);
        assertThat(longest.length()).isLessThanOrEqualTo(Transaction.DESCRIPTION_MAX_LENGTH);
        assertThat(CanteenDescriptions.canteen(event).length()).isLessThanOrEqualTo(Transaction.DESCRIPTION_MAX_LENGTH);
        assertThat(CanteenDescriptions.fiadosPaid(name, Integer.MAX_VALUE).length())
                .isLessThanOrEqualTo(Transaction.DESCRIPTION_MAX_LENGTH);
    }

    @Test
    @DisplayName("a migration V5 aumenta description e description_search para o tamanho da entidade")
    void migrationWidensDescriptionColumns() throws IOException {
        String sql;
        try (InputStream in = getClass().getResourceAsStream("/db/migration/V5__create-canteens-debtors-and-fiados.sql")) {
            assertThat(in).isNotNull();
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String size = "VARCHAR(" + Transaction.DESCRIPTION_MAX_LENGTH + ")";
        assertThat(sql).contains("ALTER COLUMN description TYPE " + size);
        assertThat(sql).contains("ALTER COLUMN description_search TYPE " + size);
    }
}
