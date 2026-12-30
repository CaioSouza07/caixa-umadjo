package com.umadjo.api.domain.attachment.backup;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.umadjo.api.infra.exception.exceptions.BackupFailedException;
import com.umadjo.api.infra.exception.exceptions.StorageObjectNotFoundException;
import com.umadjo.api.infra.storage.AttachmentStorage;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class BackupZipWriter {

    public static final String MISSING_FILE = "Não foi possível gerar o backup: o arquivo de um comprovante não foi encontrado no armazenamento.";
    public static final String SIZE_MISMATCH = "Não foi possível gerar o backup: o arquivo de um comprovante está diferente do registrado.";
    static final String TEMP_PREFIX = "caixa-backup-item-";
    private static final int BUFFER_SIZE = 64 * 1024;

    private final AttachmentStorage storage;
    private final Path tempDir;

    public BackupZipWriter(AttachmentStorage storage, Path tempDir) {
        this.storage = storage;
        this.tempDir = tempDir;
    }

    public List<BackupEntry> write(OutputStream out, BackupSnapshot snapshot, LocalDate generatedOn, String backupFileName)
            throws IOException {
        Map<UUID, String> names = BackupEntryNames.assign(snapshot.transactions());
        BackupReceiptLabels labels = new BackupReceiptLabels(names);
        List<BackupEntry> entries = new ArrayList<>();
        ZipOutputStream zip = new ZipOutputStream(out);
        zip.setLevel(6);

        zip.putNextEntry(new ZipEntry(BackupEntryNames.REPORT));
        BackupPdfWriter.write(zip, snapshot, generatedOn, backupFileName, labels::of);
        zip.closeEntry();

        zip.putNextEntry(new ZipEntry(BackupEntryNames.CSV));
        BackupCsvWriter.write(zip, snapshot.transactions(), labels::of);
        zip.closeEntry();

        for (BackupTransaction transaction : snapshot.withStoredReceipt()) {
            BackupReceipt receipt = transaction.receipt();
            entries.add(writeAttachment(zip, receipt, names.get(receipt.attachmentId())));
        }
        zip.finish();
        zip.flush();
        return entries;
    }

    private BackupEntry writeAttachment(ZipOutputStream zip, BackupReceipt receipt, String name) throws IOException {
        Path temp = Files.createTempFile(tempDir, TEMP_PREFIX, ".tmp");
        try {
            CRC32 crc = new CRC32();
            MessageDigest sha256 = BackupDigests.sha256();
            long size = copyFromStorage(receipt, temp, crc, sha256);
            if (size != receipt.sizeBytes()) {
                log.error("Backup: o arquivo {} do anexo {} tem {} bytes no storage, mas {} no banco", receipt.storageKey(),
                        receipt.attachmentId(), size, receipt.sizeBytes());
                throw new BackupFailedException(SIZE_MISMATCH);
            }
            ZipEntry entry = new ZipEntry(name);
            entry.setMethod(ZipEntry.STORED);
            entry.setSize(size);
            entry.setCompressedSize(size);
            entry.setCrc(crc.getValue());
            zip.putNextEntry(entry);
            Files.copy(temp, zip);
            zip.closeEntry();
            return new BackupEntry(receipt.attachmentId(), name, size, HexFormat.of().formatHex(sha256.digest()));
        } finally {
            BackupFiles.deleteQuietly(temp);
        }
    }

    private long copyFromStorage(BackupReceipt receipt, Path temp, CRC32 crc, MessageDigest sha256) throws IOException {
        InputStream in;
        try {
            in = storage.open(receipt.storageKey());
        } catch (StorageObjectNotFoundException ex) {
            log.error("Backup: o arquivo do anexo {} sumiu do storage (chave {})", receipt.attachmentId(), receipt.storageKey());
            throw new BackupFailedException(MISSING_FILE, ex);
        }
        long size = 0;
        byte[] buffer = new byte[BUFFER_SIZE];
        try (in; OutputStream target = Files.newOutputStream(temp)) {
            for (int read = in.read(buffer); read >= 0; read = in.read(buffer)) {
                crc.update(buffer, 0, read);
                sha256.update(buffer, 0, read);
                target.write(buffer, 0, read);
                size += read;
            }
        }
        return size;
    }
}
