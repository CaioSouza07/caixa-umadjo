package com.umadjo.api.domain.attachment.backup;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

import com.umadjo.api.infra.exception.exceptions.BackupFailedException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class BackupZipVerifier {

    public static final String VERIFICATION_FAILED = "Não foi possível gerar o backup: a conferência do arquivo ZIP falhou. Tente de novo.";

    private BackupZipVerifier() {
    }

    public static void verify(Path zipFile, List<BackupEntry> expected) {
        try (ZipFile zip = new ZipFile(zipFile.toFile())) {
            if (zip.size() != expected.size() + 2) {
                throw failure("o ZIP tem " + zip.size() + " entradas, esperadas " + (expected.size() + 2));
            }
            requirePresent(zip, BackupEntryNames.REPORT);
            requirePresent(zip, BackupEntryNames.CSV);
            for (BackupEntry entry : expected) {
                ZipEntry zipEntry = zip.getEntry(entry.name());
                if (zipEntry == null) {
                    throw failure("falta a entrada " + entry.name());
                }
                BackupDigests.Digest digest;
                try (InputStream in = zip.getInputStream(zipEntry)) {
                    digest = BackupDigests.sha256(in);
                }
                if (digest.size() != entry.sizeBytes() || !digest.hex().equals(entry.sha256())) {
                    throw failure("a entrada " + entry.name() + " não bate com o anexo " + entry.attachmentId()
                            + " (tamanho " + digest.size() + " x " + entry.sizeBytes() + ")");
                }
            }
        } catch (ZipException ex) {
            throw failure("ZIP ilegível: " + ex.getMessage());
        } catch (IOException ex) {
            throw failure("erro ao reler o ZIP: " + ex.getMessage());
        }
    }

    private static void requirePresent(ZipFile zip, String name) {
        ZipEntry entry = zip.getEntry(name);
        if (entry == null || entry.getSize() == 0) {
            throw failure("falta a entrada " + name);
        }
    }

    private static BackupFailedException failure(String detail) {
        log.error("Backup: conferência do ZIP falhou: {}", detail);
        return new BackupFailedException(VERIFICATION_FAILED);
    }
}
