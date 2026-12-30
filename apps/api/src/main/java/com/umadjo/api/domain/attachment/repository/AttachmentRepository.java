package com.umadjo.api.domain.attachment.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.umadjo.api.domain.attachment.entity.Attachment;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {

    @Query(value = """
            SELECT CAST(COALESCE(SUM(a.size_bytes), 0) AS BIGINT) AS bytes, COUNT(*) AS count
            FROM attachments a
            WHERE a.storage_key IS NOT NULL
            """, nativeQuery = true)
    StoredAttachmentsTotals sumStored();

    @Query(value = """
            SELECT COUNT(*) AS count,
                   CAST(COALESCE(SUM(a.size_bytes), 0) AS BIGINT) AS bytes,
                   TO_CHAR(MIN(t.date), 'YYYY-MM') AS "firstMonth",
                   TO_CHAR(MAX(t.date), 'YYYY-MM') AS "lastMonth"
            FROM transactions t
            JOIN attachments a ON a.id = t.receipt_id
            WHERE a.storage_key IS NOT NULL
              AND t.date <= :end
            """, nativeQuery = true)
    CleanupCandidates findCleanupCandidates(@Param("end") LocalDate end);

    @Query(value = """
            SELECT a.id AS id, a.storage_key AS "storageKey", a.size_bytes AS "sizeBytes"
            FROM attachments a
            JOIN attachment_backup_items i ON i.attachment_id = a.id
            WHERE i.backup_id = :backupId
              AND a.storage_key IS NOT NULL
            ORDER BY a.id
            FOR NO KEY UPDATE OF a
            """, nativeQuery = true)
    List<ArchivableAttachment> lockArchivable(@Param("backupId") UUID backupId);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            UPDATE attachments a
            SET storage_key = NULL, archived_in = :fileName
            FROM attachment_backup_items i
            WHERE i.attachment_id = a.id
              AND i.backup_id = :backupId
              AND a.storage_key IS NOT NULL
            """, nativeQuery = true)
    int archiveFromBackup(@Param("backupId") UUID backupId, @Param("fileName") String fileName);
}
