package com.umadjo.api.domain.attachment.backup;

import static com.umadjo.api.domain.attachment.backup.BackupFixtures.GENERATED_ON;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.pdfContent;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.snapshot;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.withReceipt;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.withoutReceipt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.infra.exception.exceptions.BackupFailedException;
import com.umadjo.api.infra.storage.LocalAttachmentStorage;

class BackupZipWriterTest {

    private static final UUID PDF_ID = UUID.fromString("11111111-aaaa-0000-0000-000000000000");
    private static final UUID PNG_ID = UUID.fromString("22222222-bbbb-0000-0000-000000000000");
    private static final byte[] PDF = pdfContent("nota", 3000);
    private static final byte[] PNG = new byte[] { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3, 4 };

    @TempDir
    Path tempDir;

    private Path work;
    private Path zipFile;
    private LocalAttachmentStorage storage;

    @BeforeEach
    void setUp() throws IOException {
        work = Files.createDirectories(tempDir.resolve("tmp"));
        storage = new LocalAttachmentStorage(tempDir.resolve("uploads"));
        storage.save("2026/04/nota.pdf", new ByteArrayInputStream(PDF), PDF.length, "application/pdf");
        storage.save("2026/05/foto.png", new ByteArrayInputStream(PNG), PNG.length, "image/png");
        zipFile = tempDir.resolve("backup.zip");
    }

    private BackupSnapshot snapshotWith(BackupTransaction... extra) {
        List<BackupTransaction> transactions = new ArrayList<>(List.of(
                withReceipt(PDF_ID, LocalDate.of(2026, 4, 2), "Nota da padaria São José", TransactionType.OUT, 4590,
                        "2026/04/nota.pdf", "application/pdf", PDF.length),
                withReceipt(PNG_ID, LocalDate.of(2026, 5, 15), "Oferta", TransactionType.IN, 10000, "2026/05/foto.png",
                        "image/png", PNG.length),
                withoutReceipt(LocalDate.of(2026, 5, 20), "Sem comprovante", TransactionType.IN, 500)));
        transactions.addAll(List.of(extra));
        return snapshot(YearMonth.of(2026, 4), YearMonth.of(2026, 5), 0, transactions);
    }

    private List<BackupEntry> write(BackupSnapshot snapshot) throws IOException {
        try (OutputStream out = Files.newOutputStream(zipFile)) {
            return new BackupZipWriter(storage, work).write(out, snapshot, GENERATED_ON, "backup-caixa-umadjo-anexos-ate-2026-05.zip");
        }
    }

    private static String sha256(byte[] content) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    }

    private List<Path> leftovers() throws IOException {
        try (Stream<Path> files = Files.list(work)) {
            return files.toList();
        }
    }

    @Test
    @DisplayName("estrutura: relatorio.pdf e lancamentos.csv DEFLATED, anexos STORED em anexos/AAAA-MM com o mesmo conteúdo e SHA-256")
    void structure() throws Exception {
        List<BackupEntry> entries = write(snapshotWith());

        assertThat(entries).extracting(BackupEntry::name).containsExactly(
                "anexos/2026-04/02-nota-da-padaria-sao-jose-111111.pdf",
                "anexos/2026-05/15-oferta-222222.png");
        assertThat(entries.get(0).sha256()).isEqualTo(sha256(PDF));
        assertThat(entries.get(0).sizeBytes()).isEqualTo(PDF.length);
        assertThat(entries.get(1).sha256()).isEqualTo(sha256(PNG));

        try (ZipFile zip = new ZipFile(zipFile.toFile())) {
            assertThat(zip.stream().map(ZipEntry::getName)).containsExactly("relatorio.pdf", "lancamentos.csv",
                    "anexos/2026-04/02-nota-da-padaria-sao-jose-111111.pdf", "anexos/2026-05/15-oferta-222222.png");
            assertThat(zip.getEntry("relatorio.pdf").getMethod()).isEqualTo(ZipEntry.DEFLATED);
            assertThat(zip.getEntry("lancamentos.csv").getMethod()).isEqualTo(ZipEntry.DEFLATED);
            ZipEntry pdf = zip.getEntry(entries.get(0).name());
            assertThat(pdf.getMethod()).isEqualTo(ZipEntry.STORED);
            try (InputStream in = zip.getInputStream(pdf)) {
                assertThat(in.readAllBytes()).isEqualTo(PDF);
            }
            try (InputStream in = zip.getInputStream(zip.getEntry(entries.get(1).name()))) {
                assertThat(in.readAllBytes()).isEqualTo(PNG);
            }
            try (InputStream in = zip.getInputStream(zip.getEntry("relatorio.pdf"))) {
                byte[] report = in.readAllBytes();
                assertThat(report.length).isGreaterThan(500);
                assertThat(new String(report, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");
            }
            try (InputStream in = zip.getInputStream(zip.getEntry("lancamentos.csv"))) {
                String csv = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertThat(csv).startsWith("\uFEFFdata;descricao;tipo;valor;comprovante\r\n")
                        .contains("02/04/2026;Nota da padaria São José;Saída;45,90;anexos/2026-04/02-nota-da-padaria-sao-jose-111111.pdf")
                        .contains("20/05/2026;Sem comprovante;Entrada;5,00;\r\n");
            }
        }
        assertThat(leftovers()).isEmpty();
        BackupZipVerifier.verify(zipFile, entries);
    }

    @Test
    @DisplayName("anexo cujo arquivo sumiu do storage: falha o backup, sem sobrar temporário")
    void missingFile() throws IOException {
        storage.delete("2026/05/foto.png");

        assertThatThrownBy(() -> write(snapshotWith()))
                .isInstanceOf(BackupFailedException.class)
                .hasMessage(BackupZipWriter.MISSING_FILE);
        assertThat(leftovers()).isEmpty();
    }

    @Test
    @DisplayName("arquivo no storage com tamanho diferente do banco: falha o backup")
    void sizeMismatch() throws IOException {
        storage.save("2026/05/foto.png", new ByteArrayInputStream(new byte[] { 1, 2 }), 2, "image/png");

        assertThatThrownBy(() -> write(snapshotWith()))
                .isInstanceOf(BackupFailedException.class)
                .hasMessage(BackupZipWriter.SIZE_MISMATCH);
        assertThat(leftovers()).isEmpty();
    }

    @Test
    @DisplayName("o anexo é lido do storage uma vez só, em streaming")
    void readsStorageOnce() throws IOException {
        var inMemory = new InMemoryAttachmentStorage() {
            int opens;

            @Override
            public InputStream open(String key) {
                opens++;
                return super.open(key);
            }
        };
        inMemory.put("2026/04/nota.pdf", PDF);
        inMemory.put("2026/05/foto.png", PNG);

        try (OutputStream out = Files.newOutputStream(zipFile)) {
            new BackupZipWriter(inMemory, work).write(out, snapshotWith(), GENERATED_ON, "b.zip");
        }

        assertThat(inMemory.opens).isEqualTo(2);
        assertThat(leftovers()).isEmpty();
    }
}
