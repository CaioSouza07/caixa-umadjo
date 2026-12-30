package com.umadjo.api.domain.attachment.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.umadjo.api.domain.attachment.dto.CleanupHistoryResponse;
import com.umadjo.api.domain.attachment.dto.CleanupRequest;
import com.umadjo.api.domain.attachment.dto.CleanupResponse;
import com.umadjo.api.domain.attachment.entity.AttachmentBackup;
import com.umadjo.api.domain.attachment.entity.AttachmentBackupStatus;
import com.umadjo.api.domain.attachment.entity.AttachmentCleanup;
import com.umadjo.api.domain.attachment.repository.ArchivableAttachment;
import com.umadjo.api.domain.attachment.repository.AttachmentBackupRepository;
import com.umadjo.api.domain.attachment.repository.AttachmentCleanupRepository;
import com.umadjo.api.domain.attachment.repository.AttachmentRepository;
import com.umadjo.api.infra.exception.exceptions.BackupNotFoundException;
import com.umadjo.api.infra.exception.exceptions.BackupNotUsableException;
import com.umadjo.api.infra.exception.exceptions.InvalidFieldException;
import com.umadjo.api.infra.storage.AttachmentStorage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttachmentCleanupService {

    public static final Duration BACKUP_VALIDITY = Duration.ofHours(24);
    public static final String BACKUP_REQUIRED = "Informe o backup.";
    public static final String BACKUP_NOT_FOUND = "Backup não encontrado";
    public static final String BACKUP_NOT_USABLE = "Backup expirado ou já usado. Gere outro.";

    private final AttachmentRepository attachmentRepository;
    private final AttachmentBackupRepository backupRepository;
    private final AttachmentCleanupRepository cleanupRepository;
    private final AttachmentStorage storage;
    private final Clock clock;

    @Transactional
    public CleanupResponse cleanup(CleanupRequest request, String performedByName) {
        if (!CleanupConfirmation.matches(request.confirmation())) {
            throw new InvalidFieldException(CleanupConfirmation.FIELD, CleanupConfirmation.MISMATCH);
        }
        if (request.backupId() == null) {
            throw new InvalidFieldException("backupId", BACKUP_REQUIRED);
        }
        AttachmentBackup backup = backupRepository.findByIdForUpdate(request.backupId())
                .orElseThrow(() -> new BackupNotFoundException(BACKUP_NOT_FOUND));
        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
        if (backup.getStatus() != AttachmentBackupStatus.READY || !now.isBefore(backup.getCreatedAt().plus(BACKUP_VALIDITY))) {
            throw new BackupNotUsableException(BACKUP_NOT_USABLE);
        }

        List<ArchivableAttachment> archivable = attachmentRepository.lockArchivable(backup.getId());
        backup.setStatus(AttachmentBackupStatus.USED);
        if (!archivable.isEmpty()) {
            int archived = attachmentRepository.archiveFromBackup(backup.getId(), backup.getFileName());
            if (archived != archivable.size()) {
                throw new IllegalStateException("Limpeza do backup " + backup.getId() + ": " + archivable.size()
                        + " anexos travados, mas " + archived + " arquivados");
            }
        }
        long bytesFreed = archivable.stream().mapToLong(ArchivableAttachment::getSizeBytes).sum();
        cleanupRepository.save(new AttachmentCleanup(null, backup.getFileName(), backup.getFirstMonth(), backup.getUntilMonth(),
                archivable.size(), bytesFreed, performedByName, now));

        List<String> keys = archivable.stream().map(ArchivableAttachment::getStorageKey).toList();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                keys.forEach(key -> deleteQuietly(key));
            }
        });
        log.info("Limpeza do backup {}: {} anexos arquivados, {} bytes liberados", backup.getFileName(), archivable.size(), bytesFreed);
        return new CleanupResponse(archivable.size(), bytesFreed, backup.getFileName());
    }

    @Transactional(readOnly = true)
    public List<CleanupHistoryResponse> history() {
        return cleanupRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(cleanup -> new CleanupHistoryResponse(cleanup.getId(), cleanup.getCreatedAt(), cleanup.getPerformedByName(),
                        cleanup.getAttachmentCount(), YearMonth.from(cleanup.getUntilMonth()).toString(),
                        YearMonth.from(cleanup.getFirstMonth()).toString(), cleanup.getBytesFreed(), cleanup.getBackupFileName()))
                .toList();
    }

    private void deleteQuietly(String key) {
        try {
            storage.delete(key);
        } catch (RuntimeException ex) {
            log.warn("Não foi possível apagar o arquivo {} do storage (anexo arquivado na limpeza); ele ficou órfão: {}", key,
                    ex.getMessage());
        }
    }
}
