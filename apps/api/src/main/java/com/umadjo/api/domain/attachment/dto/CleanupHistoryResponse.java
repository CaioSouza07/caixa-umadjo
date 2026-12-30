package com.umadjo.api.domain.attachment.dto;

import java.time.Instant;
import java.util.UUID;

public record CleanupHistoryResponse(UUID id, Instant createdAt, String performedByName, int attachmentCount,
        String untilMonth, String firstMonth, long bytesFreed, String backupFileName) {
}
