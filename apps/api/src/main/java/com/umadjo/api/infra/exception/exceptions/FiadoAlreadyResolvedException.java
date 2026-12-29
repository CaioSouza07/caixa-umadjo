package com.umadjo.api.infra.exception.exceptions;

public class FiadoAlreadyResolvedException extends RuntimeException {
    public FiadoAlreadyResolvedException(String message) {
        super(message);
    }
}
