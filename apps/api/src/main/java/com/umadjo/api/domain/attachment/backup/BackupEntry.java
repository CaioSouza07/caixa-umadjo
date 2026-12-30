package com.umadjo.api.domain.attachment.backup;

import java.util.UUID;

public record BackupEntry(UUID attachmentId, String name, long sizeBytes, String sha256) {
}
