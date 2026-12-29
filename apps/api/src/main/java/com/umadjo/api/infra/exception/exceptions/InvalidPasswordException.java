package com.umadjo.api.infra.exception.exceptions;

public class InvalidPasswordException extends RuntimeException {

    private final String field;

    public InvalidPasswordException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
