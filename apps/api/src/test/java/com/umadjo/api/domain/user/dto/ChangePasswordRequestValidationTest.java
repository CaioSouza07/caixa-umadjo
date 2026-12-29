package com.umadjo.api.domain.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class ChangePasswordRequestValidationTest {

    private static final String CURRENT_REQUIRED = "Informe a senha atual.";
    private static final String TOO_SHORT = "A nova senha precisa ter pelo menos 8 caracteres.";
    private static final String LETTERS_AND_DIGITS = "A nova senha precisa ter letras e números.";
    private static final String TOO_LONG =
            "Senha muito longa: máximo de 72 bytes (letras sem acento ocupam 1 byte; letras acentuadas e emojis, de 2 a 4)";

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

    private Map<String, String> errors(String currentPassword, String newPassword) {
        return validator.validate(new ChangePasswordRequest(currentPassword, newPassword)).stream()
                .collect(Collectors.toMap(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage));
    }

    @Test
    @DisplayName("requisição válida não tem violações")
    void valid() {
        assertThat(errors("Admin@123", "caixa2026")).isEmpty();
    }

    @Test
    @DisplayName("senha atual ausente, vazia ou só com espaços: 'Informe a senha atual.'")
    void currentRequired() {
        assertThat(errors(null, "caixa2026")).containsExactly(Map.entry("currentPassword", CURRENT_REQUIRED));
        assertThat(errors("", "caixa2026")).containsExactly(Map.entry("currentPassword", CURRENT_REQUIRED));
        assertThat(errors("   ", "caixa2026")).containsExactly(Map.entry("currentPassword", CURRENT_REQUIRED));
    }

    @Test
    @DisplayName("senha atual não segue a regra de força: curta, sem número ou com mais de 72 bytes passa no formato")
    void currentHasNoStrengthRule() {
        assertThat(errors("abc", "caixa2026")).isEmpty();
        assertThat(errors("abcdefgh", "caixa2026")).isEmpty();
        assertThat(errors("a".repeat(100), "caixa2026")).isEmpty();
    }

    @Test
    @DisplayName("nova senha com 7 caracteres falha, com 8 passa; ausente usa a mensagem de mínimo")
    void newMinLength() {
        assertThat(errors("atual", "caixa20")).containsExactly(Map.entry("newPassword", TOO_SHORT));
        assertThat(errors("atual", "caixa202")).isEmpty();
        assertThat(errors("atual", null)).containsExactly(Map.entry("newPassword", TOO_SHORT));
        assertThat(errors("atual", "")).containsExactly(Map.entry("newPassword", TOO_SHORT));
    }

    @Test
    @DisplayName("nova senha sem letras ou sem números falha")
    void newLettersAndDigits() {
        assertThat(errors("atual", "abcdefgh")).containsExactly(Map.entry("newPassword", LETTERS_AND_DIGITS));
        assertThat(errors("atual", "12345678")).containsExactly(Map.entry("newPassword", LETTERS_AND_DIGITS));
    }

    @Test
    @DisplayName("nova senha com 72 bytes passa e com 73 falha, inclusive com acentos")
    void newMaxBytes() {
        assertThat(errors("atual", "a".repeat(71) + "1")).isEmpty();
        assertThat(errors("atual", "a".repeat(72) + "1")).containsExactly(Map.entry("newPassword", TOO_LONG));
        assertThat(errors("atual", "ç".repeat(35) + "a1")).isEmpty();
        assertThat(errors("atual", "ç".repeat(35) + "ab1")).containsExactly(Map.entry("newPassword", TOO_LONG));
    }

    @Test
    @DisplayName("toString não expõe as senhas")
    void toStringHidesPasswords() {
        assertThat(new ChangePasswordRequest("segredo-atual", "segredo-novo1").toString())
                .doesNotContain("segredo-atual")
                .doesNotContain("segredo-novo1");
    }
}
