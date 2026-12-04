package com.umadjo.api.infra.exception.exceptions;

public class TransactionNotEditableException extends RuntimeException {
    public TransactionNotEditableException(String message) {
        super(message);
    }
}
