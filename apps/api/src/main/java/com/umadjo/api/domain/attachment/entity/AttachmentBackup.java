package com.umadjo.api.domain.attachment.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "attachment_backups")
@NoArgsConstructor
@Getter
@Setter
public class AttachmentBackup {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private LocalDate firstMonth;

    @Column(nullable = false, updatable = false)
    private LocalDate untilMonth;

    @Column(nullable = false, updatable = false, length = 150)
    private String fileName;

    @Column(nullable = false, updatable = false)
    private long sizeBytes;

    @Column(nullable = false, updatable = false, length = 64)
    private String sha256;

    @Column(nullable = false, updatable = false)
    private int attachmentCount;

    @Column(nullable = false, updatable = false)
    private int transactionCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AttachmentBackupStatus status;

    @Column(nullable = false, updatable = false, length = 150)
    private String createdByName;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @ElementCollection
    @CollectionTable(name = "attachment_backup_items", joinColumns = @JoinColumn(name = "backup_id"))
    private List<AttachmentBackupItem> items = new ArrayList<>();
}
