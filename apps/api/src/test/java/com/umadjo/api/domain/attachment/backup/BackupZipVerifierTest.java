package com.umadjo.api.domain.attachment.backup;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.umadjo.api.infra.exception.exceptions.BackupFailedException;

class BackupZipVerifierTest {

    private static final byte[] CONTENT = "%PDF-1.7 comprovante original".getBytes(StandardCharsets.UTF_8);
    private static final String NAME = "anexos/2026-05/01-nota-abcdef.pdf";

    @TempDir
    Path tempDir;

    private Path zip(Map<String, byte[]> entries) throws IOException {
        Path file = tempDir.resolve(UUID.randomUUID() + ".zip");
        try (OutputStream out = Files.newOutputStream(file); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (var entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return file;
    }

    private static BackupEntry expected() throws Exception {
        return new BackupEntry(UUID.randomUUID(), NAME, CONTENT.length,
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(CONTENT)));
    }

    private static Map<String, byte[]> withAttachment(byte[] attachment) {
        return Map.of("relatorio.pdf", "%PDF-".getBytes(StandardCharsets.UTF_8), "lancamentos.csv", "x".getBytes(StandardCharsets.UTF_8),
                NAME, attachment);
    }

    @Test
    @DisplayName("ZIP íntegro passa na conferência")
    void ok() throws Exception {
        Path file = zip(withAttachment(CONTENT));

        assertThatCode(() -> BackupZipVerifier.verify(file, List.of(expected()))).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("anexo corrompido (mesmo tamanho, outro conteúdo): a conferência falha")
    void corrupted() throws Exception {
        byte[] corrupted = CONTENT.clone();
        corrupted[corrupted.length - 1] ^= 0x01;
        Path file = zip(withAttachment(corrupted));

        assertThatThrownBy(() -> BackupZipVerifier.verify(file, List.of(expected())))
                .isInstanceOf(BackupFailedException.class)
                .hasMessage(BackupZipVerifier.VERIFICATION_FAILED);
    }

    @Test
    @DisplayName("anexo com tamanho diferente, anexo faltando, CSV faltando, entrada a mais ou arquivo que não é ZIP: a conferência falha")
    void otherFailures() throws Exception {
        BackupEntry expected = expected();
        Path truncated = zip(withAttachment(new byte[] { '%', 'P' }));
        Path missingAttachment = zip(Map.of("relatorio.pdf", new byte[] { 1 }, "lancamentos.csv", new byte[] { 1 },
                "anexos/2026-05/outro.pdf", CONTENT));
        Path missingCsv = zip(Map.of("relatorio.pdf", new byte[] { 1 }, NAME, CONTENT));
        Path extraEntry = zip(Map.of("relatorio.pdf", new byte[] { 1 }, "lancamentos.csv", new byte[] { 1 }, NAME, CONTENT,
                "anexos/2026-05/extra.pdf", CONTENT));
        Path notZip = Files.writeString(tempDir.resolve("nao-e-zip.zip"), "isto não é um zip");

        for (Path file : List.of(truncated, missingAttachment, missingCsv, extraEntry, notZip)) {
            assertThatThrownBy(() -> BackupZipVerifier.verify(file, List.of(expected)))
                    .as(file.getFileName().toString())
                    .isInstanceOf(BackupFailedException.class);
        }
    }
}
