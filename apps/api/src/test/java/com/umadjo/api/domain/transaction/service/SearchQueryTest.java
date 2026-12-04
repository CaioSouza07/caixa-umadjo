package com.umadjo.api.domain.transaction.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SearchQueryTest {

    @Test
    @DisplayName("q vazio ou ausente não filtra")
    void blank() {
        assertThat(SearchQuery.parse(null)).isNull();
        assertThat(SearchQuery.parse("   ")).isNull();
    }

    @Test
    @DisplayName("texto vira chave de busca sem acento e não é valor")
    void text() {
        assertThat(SearchQuery.parse("  Culto   de JOVÊNS ")).isEqualTo(new SearchQuery("culto de jovens", null));
    }

    @Test
    @DisplayName("valores em formato brasileiro viram centavos")
    void brazilianAmounts() {
        assertThat(SearchQuery.parse("86")).isEqualTo(new SearchQuery("86", 8600L));
        assertThat(SearchQuery.parse("86,4")).isEqualTo(new SearchQuery("86,4", 8640L));
        assertThat(SearchQuery.parse("86,40")).isEqualTo(new SearchQuery("86,40", 8640L));
        assertThat(SearchQuery.parse("350,00").amountCents()).isEqualTo(35000L);
        assertThat(SearchQuery.parse("1.234,56").amountCents()).isEqualTo(123456L);
        assertThat(SearchQuery.parse("1234,56").amountCents()).isEqualTo(123456L);
        assertThat(SearchQuery.parse("1.234").amountCents()).isEqualTo(123400L);
        assertThat(SearchQuery.parse("0,01").amountCents()).isEqualTo(1L);
        assertThat(SearchQuery.parse("9.999.999,99").amountCents()).isEqualTo(999_999_999L);
        assertThat(SearchQuery.parse(" 86,40 ").amountCents()).isEqualTo(8640L);
    }

    @Test
    @DisplayName("o que não é valor brasileiro válido fica só como texto")
    void notAmounts() {
        for (String q : new String[] { "86.4", "86,400", "1.23,45", "12.34", "-86", "R$ 86", "86,", ",50", "0", "0,00",
                "10.000.000,00", "86 reais" }) {
            assertThat(SearchQuery.parse(q).amountCents()).as(q).isNull();
        }
    }
}
