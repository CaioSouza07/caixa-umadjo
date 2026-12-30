package com.umadjo.api.domain.attachment.repository;

import java.util.UUID;

public interface ArchivableAttachment {

    UUID getId();

    String getStorageKey();

    long getSizeBytes();
}
