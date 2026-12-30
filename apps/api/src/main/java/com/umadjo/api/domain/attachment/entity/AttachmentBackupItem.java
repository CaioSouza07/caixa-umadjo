package com.umadjo.api.domain.attachment.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@NoArgsConstructor
@AllArgsConstructor
@Getter
public class AttachmentBackupItem {

    @Column(name = "attachment_id", nullable = false)
    private UUID attachmentId;

    @Column(nullable = false, length = 64)
    private String sha256;
}
