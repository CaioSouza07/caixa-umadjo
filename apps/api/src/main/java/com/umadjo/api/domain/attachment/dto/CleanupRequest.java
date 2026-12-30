package com.umadjo.api.domain.attachment.dto;

import java.util.UUID;

public record CleanupRequest(UUID backupId, String confirmation) {
}
