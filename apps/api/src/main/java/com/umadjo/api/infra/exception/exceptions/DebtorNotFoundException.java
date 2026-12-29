package com.umadjo.api.infra.exception.exceptions;

public class DebtorNotFoundException extends RuntimeException {
    public DebtorNotFoundException(String message) {
        super(message);
    }
}
