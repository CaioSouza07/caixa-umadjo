package com.umadjo.api.domain.attachment.repository;

import java.util.UUID;

public final class AttachmentTotalsFixtures {

    private AttachmentTotalsFixtures() {
    }

    public static StoredAttachmentsTotals stored(long bytes, long count) {
        return new StoredAttachmentsTotals() {
            @Override
            public long getBytes() {
                return bytes;
            }

            @Override
            public long getCount() {
                return count;
            }
        };
    }

    public static CleanupCandidates candidates(long count, long bytes, String firstMonth, String lastMonth) {
        return new CleanupCandidates() {
            @Override
            public long getCount() {
                return count;
            }

            @Override
            public long getBytes() {
                return bytes;
            }

            @Override
            public String getFirstMonth() {
                return firstMonth;
            }

            @Override
            public String getLastMonth() {
                return lastMonth;
            }
        };
    }

    public static ArchivableAttachment archivable(UUID id, String storageKey, long sizeBytes) {
        return new ArchivableAttachment() {
            @Override
            public UUID getId() {
                return id;
            }

            @Override
            public String getStorageKey() {
                return storageKey;
            }

            @Override
            public long getSizeBytes() {
                return sizeBytes;
            }
        };
    }
}
