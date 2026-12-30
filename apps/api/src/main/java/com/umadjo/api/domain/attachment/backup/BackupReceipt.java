package com.umadjo.api.domain.attachment.backup;

import java.util.UUID;

public record BackupReceipt(UUID attachmentId, String storageKey, String contentType, long sizeBytes, String archivedIn) {

    public boolean isStored() {
        return storageKey != null;
    }
}
