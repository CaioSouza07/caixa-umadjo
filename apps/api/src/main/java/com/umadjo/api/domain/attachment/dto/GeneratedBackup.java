package com.umadjo.api.domain.attachment.dto;

import java.nio.file.Path;
import java.util.UUID;

public record GeneratedBackup(UUID id, String fileName, Path file, long sizeBytes, String sha256, int attachmentCount,
        int transactionCount) {
}
