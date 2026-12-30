package com.umadjo.api.infra.exception.exceptions;

public class BackupNotUsableException extends RuntimeException {
    public BackupNotUsableException(String message) {
        super(message);
    }
}
