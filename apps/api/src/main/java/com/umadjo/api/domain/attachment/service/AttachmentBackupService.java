package com.umadjo.api.domain.attachment.service;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.umadjo.api.domain.attachment.backup.BackupDigests;
import com.umadjo.api.domain.attachment.backup.BackupEntry;
import com.umadjo.api.domain.attachment.backup.BackupFiles;
import com.umadjo.api.domain.attachment.backup.BackupSnapshot;
import com.umadjo.api.domain.attachment.backup.BackupZipVerifier;
import com.umadjo.api.domain.attachment.backup.BackupZipWriter;
import com.umadjo.api.domain.attachment.dto.GeneratedBackup;
import com.umadjo.api.domain.attachment.entity.AttachmentBackup;
import com.umadjo.api.infra.exception.exceptions.BackupFailedException;
import com.umadjo.api.infra.storage.AttachmentStorage;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class AttachmentBackupService {

    public static final String GENERATION_FAILED = "Não foi possível gerar o backup. Tente de novo.";
    static final String TEMP_PREFIX = "caixa-backup-";

    private final AttachmentBackupData data;
    private final AttachmentStorage storage;
    private final Clock clock;
    private final Path tempDir;

    @Autowired
    public AttachmentBackupService(AttachmentBackupData data, AttachmentStorage storage, Clock clock) {
        this(data, storage, clock, Path.of(System.getProperty("java.io.tmpdir")));
    }

    AttachmentBackupService(AttachmentBackupData data, AttachmentStorage storage, Clock clock, Path tempDir) {
        this.data = data;
        this.storage = storage;
        this.clock = clock;
        this.tempDir = tempDir;
    }

    public static String fileName(YearMonth until) {
        return "backup-caixa-umadjo-anexos-ate-" + until + ".zip";
    }

    public GeneratedBackup create(String until, String createdByName) {
        YearMonth month = CleanupMonth.parseUntil(until, clock);
        BackupSnapshot snapshot = data.snapshot(month);
        String fileName = fileName(month);
        Path zip = null;
        boolean handedOver = false;
        try {
            zip = Files.createTempFile(tempDir, TEMP_PREFIX, ".zip");
            List<BackupEntry> entries;
            try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(zip))) {
                entries = new BackupZipWriter(storage, tempDir).write(out, snapshot, LocalDate.now(clock), fileName);
            }
            BackupZipVerifier.verify(zip, entries);
            long sizeBytes = Files.size(zip);
            String sha256 = BackupDigests.sha256(zip);
            AttachmentBackup backup = data.register(snapshot, entries, fileName, sizeBytes, sha256, createdByName,
                    Instant.now(clock).truncatedTo(ChronoUnit.MICROS));
            log.info("Backup {} gerado: {} anexos, {} lançamentos, {} bytes, SHA-256 {}", fileName, entries.size(),
                    snapshot.transactions().size(), sizeBytes, sha256);
            GeneratedBackup generated = new GeneratedBackup(backup.getId(), fileName, zip, sizeBytes, sha256, entries.size(),
                    snapshot.transactions().size());
            handedOver = true;
            return generated;
        } catch (IOException ex) {
            log.error("Backup {}: falha de leitura ou escrita", fileName, ex);
            throw new BackupFailedException(GENERATION_FAILED, ex);
        } finally {
            if (!handedOver) {
                BackupFiles.deleteQuietly(zip);
            }
        }
    }
}
