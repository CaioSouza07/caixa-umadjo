package com.umadjo.api.domain.attachment.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.umadjo.api.domain.attachment.entity.AttachmentBackup;

import jakarta.persistence.LockModeType;

public interface AttachmentBackupRepository extends JpaRepository<AttachmentBackup, UUID> {

    long REGISTRATION_LOCK = 2_024_000_001L;

    @Query(value = "SELECT CAST(pg_advisory_xact_lock(:key) AS TEXT)", nativeQuery = true)
    String lockRegistration(@Param("key") long key);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE attachment_backups SET status = 'DISCARDED' WHERE status = 'READY'", nativeQuery = true)
    int discardReady();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM AttachmentBackup b WHERE b.id = :id")
    Optional<AttachmentBackup> findByIdForUpdate(@Param("id") UUID id);
}
