package com.umadjo.api.infra.exception.exceptions;

public class AttachmentTooLargeException extends RuntimeException {
    public AttachmentTooLargeException(String message) {
        super(message);
    }
}
