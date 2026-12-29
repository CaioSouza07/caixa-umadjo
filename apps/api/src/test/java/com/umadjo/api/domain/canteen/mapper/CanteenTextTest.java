package com.umadjo.api.domain.canteen.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CanteenTextTest {

    @Test
    @DisplayName("normalize: tira espaços das pontas e colapsa os do meio, inclusive NBSP e outros espaços Unicode")
    void normalize() {
        assertThat(CanteenText.normalize("  Júlia   Ramos ")).isEqualTo("Júlia Ramos");
        assertThat(CanteenText.normalize("\u00A0Júlia\u00A0\u2003Ramos\u202F")).isEqualTo("Júlia Ramos");
        assertThat(CanteenText.normalize("Culto\tde\njovens")).isEqualTo("Culto de jovens");
        assertThat(CanteenText.normalize(null)).isNull();
    }

    @Test
    @DisplayName("key: \"Júlia Ramos\" e \"julia  ramos\" são a mesma pessoa")
    void key() {
        assertThat(CanteenText.key("Júlia Ramos")).isEqualTo("julia ramos");
        assertThat(CanteenText.key("julia  ramos")).isEqualTo("julia ramos");
        assertThat(CanteenText.key("  JÚLIA\u00A0RAMOS ")).isEqualTo("julia ramos");
        assertThat(CanteenText.key("Pedro Henrique")).isEqualTo(CanteenText.key("pedro  henrique"));
        assertThat(CanteenText.key("Conceição")).isEqualTo("conceicao");
    }
}
