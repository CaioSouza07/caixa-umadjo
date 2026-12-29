package com.umadjo.api.domain.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.umadjo.api.domain.user.entity.UserRole;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/** Garante que as anotações do DTO de cadastro estão montadas como esperado. */
class CreateUserRequestValidationTest {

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

    private Set<String> invalidFields(CreateUserRequest request) {
        return validator.validate(request).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    private Set<String> messagesFor(CreateUserRequest request, String field) {
        return validator.validate(request).stream()
                .filter(v -> v.getPropertyPath().toString().equals(field))
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }

    @Test
    @DisplayName("requisição válida, com ou sem role, não tem violações")
    void validRequest() {
        assertThat(invalidFields(new CreateUserRequest("Fulano", "fulano@teste.com", "senha123", null))).isEmpty();
        assertThat(invalidFields(new CreateUserRequest("Fulano", "fulano@teste.com", "senha123", UserRole.ADMIN))).isEmpty();
    }

    @Test
    @DisplayName("nome vazio, só com espaços ou acima de 150 caracteres é inválido")
    void invalidName() {
        assertThat(invalidFields(new CreateUserRequest("", "a@b.com", "senha123", null))).containsExactly("name");
        assertThat(invalidFields(new CreateUserRequest("   ", "a@b.com", "senha123", null))).containsExactly("name");
        assertThat(invalidFields(new CreateUserRequest("A".repeat(151), "a@b.com", "senha123", null))).containsExactly("name");
        assertThat(invalidFields(new CreateUserRequest("A".repeat(150), "a@b.com", "senha123", null))).isEmpty();
    }

    @Test
    @DisplayName("e-mail vazio, mal formatado ou acima de 254 caracteres é inválido")
    void invalidEmail() {
        assertThat(invalidFields(new CreateUserRequest("A", "", "senha123", null))).containsExactly("email");
        assertThat(invalidFields(new CreateUserRequest("A", "sem-arroba", "senha123", null))).containsExactly("email");
        assertThat(messagesFor(new CreateUserRequest("A", "a".repeat(64) + "@" + "b".repeat(186) + ".com", "senha123", null), "email"))
                .contains("E-mail pode ter no máximo 254 caracteres");
    }

    private static final String PASSWORD_TOO_SHORT = "A senha precisa ter pelo menos 8 caracteres.";
    private static final String PASSWORD_LETTERS_AND_DIGITS = "A senha precisa ter letras e números.";
    private static final String PASSWORD_TOO_LONG =
            "Senha muito longa: máximo de 72 bytes (letras sem acento ocupam 1 byte; letras acentuadas e emojis, de 2 a 4)";

    @Test
    @DisplayName("senha ausente ou vazia é obrigatória")
    void passwordRequired() {
        assertThat(messagesFor(new CreateUserRequest("A", "a@b.com", null, null), "password"))
                .containsExactly("Senha é obrigatória");
        assertThat(messagesFor(new CreateUserRequest("A", "a@b.com", "", null), "password"))
                .containsExactlyInAnyOrder("Senha é obrigatória", PASSWORD_TOO_SHORT);
    }

    @Test
    @DisplayName("senha com 7 caracteres é inválida, com 8 é válida")
    void passwordMinLength() {
        assertThat(messagesFor(new CreateUserRequest("A", "a@b.com", "senha12", null), "password"))
                .containsExactly(PASSWORD_TOO_SHORT);
        assertThat(invalidFields(new CreateUserRequest("A", "a@b.com", "senha123", null))).isEmpty();
    }

    @Test
    @DisplayName("senha sem letras ou sem números é inválida")
    void passwordLettersAndDigits() {
        assertThat(messagesFor(new CreateUserRequest("A", "a@b.com", "abcdefgh", null), "password"))
                .containsExactly(PASSWORD_LETTERS_AND_DIGITS);
        assertThat(messagesFor(new CreateUserRequest("A", "a@b.com", "12345678", null), "password"))
                .containsExactly(PASSWORD_LETTERS_AND_DIGITS);
    }

    @Test
    @DisplayName("senha com exatamente 72 bytes passa, em ASCII ou com acentos")
    void passwordWithExactly72BytesIsValid() {
        assertThat(invalidFields(new CreateUserRequest("A", "a@b.com", "x".repeat(71) + "1", null))).isEmpty();
        assertThat(invalidFields(new CreateUserRequest("A", "a@b.com", "ç".repeat(35) + "a1", null))).isEmpty();
    }

    @Test
    @DisplayName("senha com 73 bytes falha com a mensagem em bytes")
    void passwordWith73BytesIsInvalid() {
        assertThat(messagesFor(new CreateUserRequest("A", "a@b.com", "x".repeat(72) + "1", null), "password"))
                .containsExactly(PASSWORD_TOO_LONG);
    }

    @Test
    @DisplayName("senha com até 72 caracteres, mas mais de 72 bytes por causa de acentos ou emojis, falha com a mensagem em bytes")
    void multibytePasswordUnder72CharsButOver72BytesIsInvalid() {
        String oneAccentOver = "x".repeat(70) + "1é";
        String accents = "ç".repeat(36) + "1";
        String emojis = "😀".repeat(18) + "a1";

        assertThat(oneAccentOver).hasSize(72);
        assertThat(accents.codePointCount(0, accents.length())).isLessThanOrEqualTo(72);
        assertThat(emojis.codePointCount(0, emojis.length())).isLessThanOrEqualTo(72);

        assertThat(messagesFor(new CreateUserRequest("A", "a@b.com", oneAccentOver, null), "password"))
                .containsExactly(PASSWORD_TOO_LONG);
        assertThat(messagesFor(new CreateUserRequest("A", "a@b.com", accents, null), "password"))
                .containsExactly(PASSWORD_TOO_LONG);
        assertThat(messagesFor(new CreateUserRequest("A", "a@b.com", emojis, null), "password"))
                .containsExactly(PASSWORD_TOO_LONG);
    }

    @Test
    @DisplayName("toString não expõe a senha")
    void toStringHidesPassword() {
        assertThat(new CreateUserRequest("A", "a@b.com", "segredo123", null).toString()).doesNotContain("segredo123");
    }
}
