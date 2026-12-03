package com.umadjo.api.domain.transaction.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DescriptionNormalizerTest {

    @Test
    @DisplayName("normalize: tira espaços das pontas e colapsa os internos, mantendo maiúsculas e acentos")
    void normalizeTrimsAndCollapses() {
        assertThat(DescriptionNormalizer.normalize("  Oferta   do\tculto \n de  Jovens  ")).isEqualTo("Oferta do culto de Jovens");
        assertThat(DescriptionNormalizer.normalize("Café")).isEqualTo("Café");
    }

    @Test
    @DisplayName("normalize: só espaços vira vazio e null continua null")
    void normalizeBlankAndNull() {
        assertThat(DescriptionNormalizer.normalize("   ")).isEmpty();
        assertThat(DescriptionNormalizer.normalize(null)).isNull();
    }

    @Test
    @DisplayName("toSearchKey: minúsculas, sem acentos e com espaços colapsados")
    void searchKey() {
        assertThat(DescriptionNormalizer.toSearchKey("  Ação   de GRAÇAS — Pão  ")).isEqualTo("acao de gracas — pao");
        assertThat(DescriptionNormalizer.toSearchKey("ÇÃÉÍÕÜ")).isEqualTo("caeiou");
        assertThat(DescriptionNormalizer.toSearchKey(null)).isNull();
    }

    @Test
    @DisplayName("toSearchKey: acento solto entre espaços não deixa espaço duplo")
    void searchKeyWithLooseMark() {
        assertThat(DescriptionNormalizer.toSearchKey("a \u0301 b")).isEqualTo("a b");
    }
}
