package com.umadjo.api.infra.exception.exceptions;

public class BackupNotFoundException extends RuntimeException {
    public BackupNotFoundException(String message) {
        super(message);
    }
}
