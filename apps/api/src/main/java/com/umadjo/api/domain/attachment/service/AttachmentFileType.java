package com.umadjo.api.domain.attachment.service;

import java.util.Arrays;
import java.util.Optional;

public enum AttachmentFileType {

    PDF("application/pdf", "pdf", new byte[] { '%', 'P', 'D', 'F', '-' }),
    JPEG("image/jpeg", "jpg", new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF }),
    PNG("image/png", "png", new byte[] { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' });

    public static final int HEADER_SIZE = 8;

    private final String contentType;
    private final String extension;
    private final byte[] signature;

    AttachmentFileType(String contentType, String extension, byte[] signature) {
        this.contentType = contentType;
        this.extension = extension;
        this.signature = signature;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }

    public static Optional<AttachmentFileType> detect(byte[] header) {
        if (header == null) {
            return Optional.empty();
        }
        return Arrays.stream(values()).filter(type -> type.matches(header)).findFirst();
    }

    private boolean matches(byte[] header) {
        return header.length >= signature.length
                && Arrays.equals(header, 0, signature.length, signature, 0, signature.length);
    }
}
