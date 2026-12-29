package com.umadjo.api.domain.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class UpdateProfileRequestValidationTest {

    private static final String TOO_SHORT = "O nome precisa ter pelo menos 2 letras.";
    private static final String TOO_LONG = "O nome pode ter no máximo 40 caracteres.";

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private List<String> messages(String name) {
        return validator.validate(new UpdateProfileRequest(name)).stream().map(ConstraintViolation::getMessage).toList();
    }

    @Test
    @DisplayName("normaliza: tira espaços das pontas e colapsa os internos, inclusive NBSP e tab")
    void normalizesName() {
        assertThat(new UpdateProfileRequest("  Tesouraria   da\u00A0\tUMADJO  ").name()).isEqualTo("Tesouraria da UMADJO");
        assertThat(new UpdateProfileRequest(null).name()).isNull();
    }

    @Test
    @DisplayName("1 caractere falha e 2 passam, contados depois de normalizar")
    void minLengthBoundary() {
        assertThat(messages("A")).containsExactly(TOO_SHORT);
        assertThat(messages(" A ")).containsExactly(TOO_SHORT);
        assertThat(messages("Ab")).isEmpty();
        assertThat(messages("  Ab  ")).isEmpty();
    }

    @Test
    @DisplayName("ausente, vazio ou só com espaços: mensagem de mínimo")
    void missingOrBlank() {
        assertThat(messages(null)).containsExactly(TOO_SHORT);
        assertThat(messages("")).containsExactly(TOO_SHORT);
        assertThat(messages("   ")).containsExactly(TOO_SHORT);
    }

    @Test
    @DisplayName("40 caracteres passam e 41 falham, contados depois de normalizar")
    void maxLengthBoundary() {
        assertThat(messages("A".repeat(40))).isEmpty();
        assertThat(messages("A".repeat(41))).containsExactly(TOO_LONG);
        assertThat(messages("   " + "A".repeat(40) + "   ")).isEmpty();
        assertThat(messages("A".repeat(20) + "     " + "B".repeat(19))).isEmpty();
        assertThat(messages("A".repeat(20) + "     " + "B".repeat(20))).containsExactly(TOO_LONG);
    }
}
