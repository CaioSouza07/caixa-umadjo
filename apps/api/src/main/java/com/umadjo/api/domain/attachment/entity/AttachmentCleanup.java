package com.umadjo.api.domain.attachment.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "attachment_cleanups")
@NoArgsConstructor
@AllArgsConstructor
@Getter
public class AttachmentCleanup {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false, length = 150)
    private String backupFileName;

    @Column(nullable = false, updatable = false)
    private LocalDate firstMonth;

    @Column(nullable = false, updatable = false)
    private LocalDate untilMonth;

    @Column(nullable = false, updatable = false)
    private int attachmentCount;

    @Column(nullable = false, updatable = false)
    private long bytesFreed;

    @Column(nullable = false, updatable = false, length = 150)
    private String performedByName;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
