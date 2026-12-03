package com.umadjo.api.domain.transaction.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.umadjo.api.infra.time.TimeConfig;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class TransactionRequestValidationTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-21T02:30:00Z"), TimeConfig.ZONE);
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 20);

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.byDefaultProvider().configure().clockProvider(() -> CLOCK).buildValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private Map<String, String> errors(TransactionRequest request) {
        return validator.validate(request).stream()
                .collect(Collectors.toMap(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage));
    }

    @Test
    @DisplayName("requisição válida de entrada e de saída não tem violações")
    void valid() {
        assertThat(errors(new TransactionRequest(TODAY, "Oferta", "IN", 1L))).isEmpty();
        assertThat(errors(new TransactionRequest(TODAY.minusYears(3), "Aluguel", "OUT", 999_999_999L))).isEmpty();
    }

    @Test
    @DisplayName("tudo vazio: uma mensagem por campo")
    void allMissing() {
        assertThat(errors(new TransactionRequest(null, null, null, null))).containsExactlyInAnyOrderEntriesOf(Map.of(
                "date", "Informe a data do lançamento.",
                "description", "Informe a descrição do lançamento.",
                "type", "Tipo deve ser IN ou OUT.",
                "amountCents", "Informe um valor maior que zero."));
    }

    @Test
    @DisplayName("data: hoje no fuso de São Paulo vale, amanhã é futuro")
    void futureDate() {
        assertThat(errors(new TransactionRequest(TODAY, "x", "IN", 1L))).isEmpty();
        assertThat(errors(new TransactionRequest(TODAY.plusDays(1), "x", "IN", 1L)))
                .containsExactlyEntriesOf(Map.of("date", "A data não pode ser no futuro."));
    }

    @Test
    @DisplayName("descrição só com espaços é obrigatória")
    void blankDescription() {
        assertThat(errors(new TransactionRequest(TODAY, "   \t ", "IN", 1L)))
                .containsExactlyEntriesOf(Map.of("description", "Informe a descrição do lançamento."));
    }

    @Test
    @DisplayName("descrição: o limite de 120 caracteres vale depois de normalizar")
    void descriptionLength() {
        String exactly120 = "a".repeat(120);
        assertThat(errors(new TransactionRequest(TODAY, exactly120, "IN", 1L))).isEmpty();
        assertThat(errors(new TransactionRequest(TODAY, "  " + "a".repeat(60) + "     " + "b".repeat(59) + "  ", "IN", 1L))).isEmpty();
        assertThat(errors(new TransactionRequest(TODAY, exactly120 + "a", "IN", 1L)))
                .containsExactlyEntriesOf(Map.of("description", "A descrição pode ter no máximo 120 caracteres."));
    }

    @Test
    @DisplayName("o record guarda a descrição normalizada")
    void recordNormalizesDescription() {
        assertThat(new TransactionRequest(TODAY, "  Oferta   do culto ", "IN", 1L).description()).isEqualTo("Oferta do culto");
    }

    @Test
    @DisplayName("tipo: CANTINA e valores desconhecidos são recusados")
    void type() {
        for (String type : new String[] { "CANTINA", "in", "FOO", "" }) {
            assertThat(errors(new TransactionRequest(TODAY, "x", type, 1L))).as(type)
                    .containsExactlyEntriesOf(Map.of("type", "Tipo deve ser IN ou OUT."));
        }
    }

    @Test
    @DisplayName("valor: zero e negativo pedem valor maior que zero; acima de 999999999 passa do máximo")
    void amount() {
        assertThat(errors(new TransactionRequest(TODAY, "x", "IN", 0L)))
                .containsExactlyEntriesOf(Map.of("amountCents", "Informe um valor maior que zero."));
        assertThat(errors(new TransactionRequest(TODAY, "x", "IN", -100L)))
                .containsExactlyEntriesOf(Map.of("amountCents", "Informe um valor maior que zero."));
        assertThat(errors(new TransactionRequest(TODAY, "x", "IN", 1_000_000_000L)))
                .containsExactlyEntriesOf(Map.of("amountCents", "O valor máximo é R$ 9.999.999,99."));
    }
}
