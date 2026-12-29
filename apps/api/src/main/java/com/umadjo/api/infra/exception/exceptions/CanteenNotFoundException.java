package com.umadjo.api.infra.exception.exceptions;

public class CanteenNotFoundException extends RuntimeException {
    public CanteenNotFoundException(String message) {
        super(message);
    }
}
