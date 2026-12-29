package com.umadjo.api.domain.canteen.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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

class CanteenRequestValidationTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-21T02:30:00Z"), TimeConfig.ZONE);
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 20);
    private static final FiadoRequest PEDRO = new FiadoRequest("Pedro Henrique", "2 salgados", 1400L);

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

    private Map<String, String> errors(Object request) {
        return validator.validate(request).stream()
                .collect(Collectors.toMap(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage));
    }

    @Test
    @DisplayName("cantina só com recebido, só com fiado ou com os dois é válida")
    void valid() {
        assertThat(errors(new CanteenRequest("Culto de jovens", TODAY, 24500L, null))).isEmpty();
        assertThat(errors(new CanteenRequest("Culto de jovens", TODAY, 0L, List.of(PEDRO)))).isEmpty();
        assertThat(errors(new CanteenRequest("Culto de jovens", TODAY.minusYears(2), 999_999_999L, List.of(PEDRO)))).isEmpty();
    }

    @Test
    @DisplayName("tudo vazio: nome, data e a regra de recebido ou fiado")
    void allMissing() {
        assertThat(errors(new CanteenRequest(null, null, null, null))).containsExactlyInAnyOrderEntriesOf(Map.of(
                "name", "Informe o nome do evento.",
                "date", "Informe a data da cantina.",
                "receivedOrFiados", "Informe o valor recebido ou adicione pelo menos um fiado."));
    }

    @Test
    @DisplayName("nome em branco ou só com espaços (inclusive NBSP) é recusado; 80 caracteres passam e 81 não")
    void name() {
        assertThat(errors(new CanteenRequest(" \u00A0\t ", TODAY, 100L, null))).containsExactlyEntriesOf(Map.of(
                "name", "Informe o nome do evento."));
        assertThat(errors(new CanteenRequest("a".repeat(80), TODAY, 100L, null))).isEmpty();
        assertThat(errors(new CanteenRequest("a".repeat(81), TODAY, 100L, null))).containsExactlyEntriesOf(Map.of(
                "name", "O nome do evento pode ter no máximo 80 caracteres."));
    }

    @Test
    @DisplayName("o limite de 80 vale depois de normalizar os espaços")
    void nameLengthAfterNormalizing() {
        var request = new CanteenRequest("  " + "a".repeat(40) + "     " + "b".repeat(39) + "  ", TODAY, 100L, null);
        assertThat(request.name()).hasSize(80);
        assertThat(errors(request)).isEmpty();
    }

    @Test
    @DisplayName("data: hoje no fuso de São Paulo vale, amanhã é futuro")
    void futureDate() {
        assertThat(errors(new CanteenRequest("Culto", TODAY.plusDays(1), 100L, null))).containsExactlyEntriesOf(Map.of(
                "date", "A data não pode ser no futuro."));
    }

    @Test
    @DisplayName("recebido negativo só mostra a mensagem do negativo; acima do máximo é recusado")
    void receivedCents() {
        assertThat(errors(new CanteenRequest("Culto", TODAY, -1L, null))).containsExactlyEntriesOf(Map.of(
                "receivedCents", "O valor recebido não pode ser negativo."));
        assertThat(errors(new CanteenRequest("Culto", TODAY, 1_000_000_000L, null))).containsExactlyEntriesOf(Map.of(
                "receivedCents", "O valor máximo é R$ 9.999.999,99."));
    }

    @Test
    @DisplayName("recebido zero e lista vazia: pede o recebido ou um fiado")
    void receivedOrFiados() {
        assertThat(errors(new CanteenRequest("Culto", TODAY, 0L, List.of()))).containsExactlyEntriesOf(Map.of(
                "receivedOrFiados", "Informe o valor recebido ou adicione pelo menos um fiado."));
    }

    @Test
    @DisplayName("recebido ausente vira 0 e lista ausente vira vazia")
    void defaults() {
        var request = new CanteenRequest("Culto", TODAY, null, null);
        assertThat(request.receivedCents()).isZero();
        assertThat(request.fiados()).isEmpty();
    }

    @Test
    @DisplayName("erros dos fiados vêm com o índice no caminho; item nulo é recusado")
    void nestedFiados() {
        List<FiadoRequest> fiados = new ArrayList<>(Arrays.asList(new FiadoRequest(" ", null, 0L), null));
        assertThat(errors(new CanteenRequest("Culto", TODAY, 0L, fiados))).containsExactlyInAnyOrderEntriesOf(Map.of(
                "fiados[0].debtorName", "Informe o nome de quem pegou fiado.",
                "fiados[0].amountCents", "Informe o valor do fiado.",
                "fiados[1].<list element>", "Fiado inválido."));
    }

    @Test
    @DisplayName("fiado: nome e valor obrigatórios, limites de 80 caracteres e do valor máximo")
    void fiado() {
        assertThat(errors(new FiadoRequest(null, null, null))).containsExactlyInAnyOrderEntriesOf(Map.of(
                "debtorName", "Informe o nome de quem pegou fiado.",
                "amountCents", "Informe o valor do fiado."));
        assertThat(errors(new FiadoRequest("a".repeat(81), "b".repeat(81), 1_000_000_000L))).containsExactlyInAnyOrderEntriesOf(Map.of(
                "debtorName", "O nome pode ter no máximo 80 caracteres.",
                "description", "A descrição pode ter no máximo 80 caracteres.",
                "amountCents", "O valor máximo é R$ 9.999.999,99."));
        assertThat(errors(new FiadoRequest("a".repeat(80), "b".repeat(80), 999_999_999L))).isEmpty();
        assertThat(errors(new FiadoRequest("Pedro", null, -5L))).containsExactlyEntriesOf(Map.of(
                "amountCents", "Informe o valor do fiado."));
    }

    @Test
    @DisplayName("fiado: nome e descrição normalizados; descrição vazia vira \"Itens da cantina\"")
    void fiadoNormalization() {
        var fiado = new FiadoRequest("  Júlia\u00A0\u00A0 Ramos ", "  2   salgados ", 1000L);
        assertThat(fiado.debtorName()).isEqualTo("Júlia Ramos");
        assertThat(fiado.description()).isEqualTo("2 salgados");
        assertThat(new FiadoRequest("Júlia", null, 1L).description()).isEqualTo("Itens da cantina");
        assertThat(new FiadoRequest("Júlia", "   ", 1L).description()).isEqualTo("Itens da cantina");
    }
}
