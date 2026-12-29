package com.umadjo.api.infra.exception.exceptions;

public class InvalidAttachmentException extends RuntimeException {

    public static final String FIELD = "file";

    public InvalidAttachmentException(String message) {
        super(message);
    }
}
