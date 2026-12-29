package com.umadjo.api.infra.validation;

import java.nio.charset.StandardCharsets;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class StrongPasswordValidator implements ConstraintValidator<StrongPassword, String> {

    private String tooShortMessage;
    private String lettersAndDigitsMessage;
    private String tooLongMessage;

    @Override
    public void initialize(StrongPassword annotation) {
        this.tooShortMessage = annotation.tooShortMessage();
        this.lettersAndDigitsMessage = annotation.lettersAndDigitsMessage();
        this.tooLongMessage = annotation.tooLongMessage();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        String violation = firstViolation(value);
        if (violation == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(violation).addConstraintViolation();
        return false;
    }

    private String firstViolation(String value) {
        if (value.codePointCount(0, value.length()) < StrongPassword.MIN_LENGTH) {
            return tooShortMessage;
        }
        if (!hasLetterAndDigit(value)) {
            return lettersAndDigitsMessage;
        }
        if (value.getBytes(StandardCharsets.UTF_8).length > StrongPassword.MAX_BYTES) {
            return tooLongMessage;
        }
        return null;
    }

    private static boolean hasLetterAndDigit(String value) {
        return value.codePoints().anyMatch(Character::isLetter) && value.codePoints().anyMatch(Character::isDigit);
    }
}
