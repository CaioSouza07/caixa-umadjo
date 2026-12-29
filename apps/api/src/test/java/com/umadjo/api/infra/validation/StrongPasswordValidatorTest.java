package com.umadjo.api.infra.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class StrongPasswordValidatorTest {

    private static final String TOO_SHORT = "A senha precisa ter pelo menos 8 caracteres.";
    private static final String LETTERS_AND_DIGITS = "A senha precisa ter letras e números.";
    private static final String TOO_LONG =
            "Senha muito longa: máximo de 72 bytes (letras sem acento ocupam 1 byte; letras acentuadas e emojis, de 2 a 4)";
    private static final String EMOJI = "😀";

    private static ValidatorFactory factory;
    private static Validator validator;

    record DefaultMessages(@StrongPassword String password) {}

    record CustomMessages(
        @StrongPassword(tooShortMessage = "curta", lettersAndDigitsMessage = "fraca", tooLongMessage = "longa")
        String password) {}

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private List<String> messages(String password) {
        return validator.validate(new DefaultMessages(password)).stream().map(ConstraintViolation::getMessage).toList();
    }

    private static int bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8).length;
    }

    @Test
    @DisplayName("null é válido: a obrigatoriedade fica com @NotNull/@NotBlank")
    void nullIsValid() {
        assertThat(messages(null)).isEmpty();
    }

    @Test
    @DisplayName("tamanho: 7 caracteres falha, 8 passa")
    void minLengthBoundary() {
        assertThat(messages("abcdef1")).containsExactly(TOO_SHORT);
        assertThat(messages("abcdefg1")).isEmpty();
        assertThat(messages("")).containsExactly(TOO_SHORT);
    }

    @Test
    @DisplayName("tamanho conta caracteres, não unidades UTF-16: 7 com emoji falha mesmo com length() 8")
    void minLengthCountsCodePoints() {
        String sevenWithEmoji = "abcde1" + EMOJI;
        assertThat(sevenWithEmoji).hasSize(8);
        assertThat(messages(sevenWithEmoji)).containsExactly(TOO_SHORT);
        assertThat(messages("abcdef1" + EMOJI)).isEmpty();
    }

    @Test
    @DisplayName("precisa de letras e números: só letras ou só números falha")
    void lettersAndDigits() {
        assertThat(messages("abcdefgh")).containsExactly(LETTERS_AND_DIGITS);
        assertThat(messages("12345678")).containsExactly(LETTERS_AND_DIGITS);
        assertThat(messages("!@#$%^&*")).containsExactly(LETTERS_AND_DIGITS);
        assertThat(messages("1234567!")).containsExactly(LETTERS_AND_DIGITS);
        assertThat(messages("caixa2026")).isEmpty();
        assertThat(messages("12345678a")).isEmpty();
    }

    @Test
    @DisplayName("letras acentuadas contam como letras")
    void accentedLettersCount() {
        assertThat(messages("çãéíõú12")).isEmpty();
        assertThat(messages("ÇÃÉÍÕÚÑ1")).isEmpty();
    }

    @Test
    @DisplayName("72 bytes passa e 73 falha, em ASCII")
    void maxBytesAscii() {
        String ascii72 = "a".repeat(71) + "1";
        String ascii73 = "a".repeat(72) + "1";
        assertThat(bytes(ascii72)).isEqualTo(72);
        assertThat(bytes(ascii73)).isEqualTo(73);

        assertThat(messages(ascii72)).isEmpty();
        assertThat(messages(ascii73)).containsExactly(TOO_LONG);
    }

    @Test
    @DisplayName("72 bytes passa e 73 falha, com caracteres de mais de um byte")
    void maxBytesMultibyte() {
        String accents72 = "ç".repeat(35) + "a1";
        String accents73 = "ç".repeat(35) + "ab1";
        String emojis72 = EMOJI.repeat(17) + "abc1";
        String emojis73 = EMOJI.repeat(17) + "abcd1";
        assertThat(bytes(accents72)).isEqualTo(72);
        assertThat(bytes(accents73)).isEqualTo(73);
        assertThat(bytes(emojis72)).isEqualTo(72);
        assertThat(bytes(emojis73)).isEqualTo(73);

        assertThat(messages(accents72)).isEmpty();
        assertThat(messages(accents73)).containsExactly(TOO_LONG);
        assertThat(messages(emojis72)).isEmpty();
        assertThat(messages(emojis73)).containsExactly(TOO_LONG);
    }

    @Test
    @DisplayName("menos de 72 caracteres mas mais de 72 bytes falha pelo limite em bytes")
    void fewCharactersButTooManyBytes() {
        String value = "é".repeat(36) + "1";
        assertThat(value.length()).isLessThan(72);
        assertThat(messages(value)).containsExactly(TOO_LONG);
    }

    @Test
    @DisplayName("devolve uma mensagem só, na ordem: tamanho, letras e números, bytes")
    void reportsFirstFailingRuleOnly() {
        assertThat(messages("abc")).containsExactly(TOO_SHORT);
        assertThat(messages("a".repeat(80))).containsExactly(LETTERS_AND_DIGITS);
    }

    @Test
    @DisplayName("as mensagens podem ser trocadas por campo")
    void customMessages() {
        assertThat(validator.validate(new CustomMessages("abc"))).extracting(ConstraintViolation::getMessage).containsExactly("curta");
        assertThat(validator.validate(new CustomMessages("abcdefgh"))).extracting(ConstraintViolation::getMessage).containsExactly("fraca");
        assertThat(validator.validate(new CustomMessages("a".repeat(72) + "1"))).extracting(ConstraintViolation::getMessage).containsExactly("longa");
    }
}
