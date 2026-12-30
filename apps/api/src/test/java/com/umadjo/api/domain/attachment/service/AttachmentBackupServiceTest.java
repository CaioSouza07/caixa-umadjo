package com.umadjo.api.domain.attachment.service;

import static com.umadjo.api.domain.attachment.backup.BackupFixtures.pdfContent;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.snapshot;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.withReceipt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.umadjo.api.domain.attachment.backup.BackupEntry;
import com.umadjo.api.domain.attachment.backup.BackupSnapshot;
import com.umadjo.api.domain.attachment.backup.InMemoryAttachmentStorage;
import com.umadjo.api.domain.attachment.dto.GeneratedBackup;
import com.umadjo.api.domain.attachment.entity.AttachmentBackup;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.infra.exception.exceptions.BackupFailedException;
import com.umadjo.api.infra.exception.exceptions.InvalidFieldException;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class AttachmentBackupServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-10T15:00:00.123456789Z");
    private static final Clock CLOCK = Clock.fixed(NOW, TimeConfig.ZONE);
    private static final UUID ATTACHMENT_ID = UUID.fromString("cccccc33-0000-0000-0000-000000000000");
    private static final byte[] CONTENT = pdfContent("comprovante", 5000);
    private static final String FILE_NAME = "backup-caixa-umadjo-anexos-ate-2026-05.zip";

    @Mock
    private AttachmentBackupData data;

    @TempDir
    Path tempDir;

    private InMemoryAttachmentStorage storage;
    private AttachmentBackupService service;
    private BackupSnapshot snapshot;

    @BeforeEach
    void setUp() {
        storage = new InMemoryAttachmentStorage();
        storage.put("2026/05/a.pdf", CONTENT);
        service = new AttachmentBackupService(data, storage, CLOCK, tempDir);
        snapshot = snapshot(YearMonth.of(2026, 5), YearMonth.of(2026, 5), 0, List.of(withReceipt(ATTACHMENT_ID,
                LocalDate.of(2026, 5, 4), "Nota", TransactionType.OUT, 100, "2026/05/a.pdf", "application/pdf", CONTENT.length)));
    }

    private List<Path> tempFiles() throws IOException {
        try (Stream<Path> files = Files.list(tempDir)) {
            return files.toList();
        }
    }

    private AttachmentBackup registered() {
        AttachmentBackup backup = new AttachmentBackup();
        backup.setId(UUID.randomUUID());
        return backup;
    }

    @Test
    @DisplayName("gera, confere e registra: devolve o ZIP temporário com tamanho e SHA-256 do arquivo e os itens exatos")
    @SuppressWarnings("unchecked")
    void create() throws Exception {
        when(data.snapshot(YearMonth.of(2026, 5))).thenReturn(snapshot);
        AttachmentBackup backup = registered();
        ArgumentCaptor<List<BackupEntry>> entries = ArgumentCaptor.forClass(List.class);
        when(data.register(eq(snapshot), entries.capture(), eq(FILE_NAME), anyLong(), anyString(), eq("Admin"),
                eq(Instant.parse("2026-06-10T15:00:00.123456Z")))).thenReturn(backup);

        GeneratedBackup generated = service.create("2026-05", "Admin");

        assertThat(generated.id()).isEqualTo(backup.getId());
        assertThat(generated.fileName()).isEqualTo(FILE_NAME);
        assertThat(generated.attachmentCount()).isEqualTo(1);
        assertThat(generated.transactionCount()).isEqualTo(1);
        assertThat(generated.file()).exists().hasParent(tempDir);
        assertThat(generated.sizeBytes()).isEqualTo(Files.size(generated.file()));
        assertThat(generated.sha256()).isEqualTo(HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(generated.file()))));
        assertThat(entries.getValue()).singleElement().satisfies(entry -> {
            assertThat(entry.attachmentId()).isEqualTo(ATTACHMENT_ID);
            assertThat(entry.sha256()).isEqualTo(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(CONTENT)));
        });
        try (ZipFile zip = new ZipFile(generated.file().toFile())) {
            assertThat(zip.size()).isEqualTo(3);
        }
        assertThat(tempFiles()).containsExactly(generated.file());
    }

    @Test
    @DisplayName("anexo sumido do storage: falha, não registra o backup e apaga o temporário")
    void missingFile() throws Exception {
        storage.delete("2026/05/a.pdf");
        when(data.snapshot(YearMonth.of(2026, 5))).thenReturn(snapshot);

        assertThatThrownBy(() -> service.create("2026-05", "Admin")).isInstanceOf(BackupFailedException.class);

        verify(data, never()).register(any(), anyList(), anyString(), anyLong(), anyString(), anyString(), any());
        assertThat(tempFiles()).isEmpty();
    }

    @Test
    @DisplayName("falha ao registrar no banco: apaga o temporário e repassa o erro")
    void registerFails() throws Exception {
        when(data.snapshot(YearMonth.of(2026, 5))).thenReturn(snapshot);
        when(data.register(any(), anyList(), anyString(), anyLong(), anyString(), anyString(), any()))
                .thenThrow(new IllegalStateException("banco fora"));

        assertThatThrownBy(() -> service.create("2026-05", "Admin")).isInstanceOf(IllegalStateException.class);

        assertThat(tempFiles()).isEmpty();
    }

    @Test
    @DisplayName("sem nada a limpar: 400 em until, sem gerar ZIP nem registrar")
    void nothingToClean() throws Exception {
        when(data.snapshot(YearMonth.of(2026, 5)))
                .thenThrow(new InvalidFieldException(CleanupMonth.FIELD, CleanupMonth.NOTHING_TO_CLEAN));

        assertThatThrownBy(() -> service.create("2026-05", "Admin"))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessage("Não há anexos até esse mês.");

        verify(data, never()).register(any(), anyList(), anyString(), anyLong(), anyString(), anyString(), any());
        assertThat(tempFiles()).isEmpty();
    }

    @Test
    @DisplayName("until no mês atual ou malformado: 400 sem ler o banco")
    void invalidUntil() {
        assertThatThrownBy(() -> service.create("2026-06", "Admin")).isInstanceOf(InvalidFieldException.class)
                .hasMessage(CleanupMonth.NOT_PAST);
        assertThatThrownBy(() -> service.create("junho", "Admin")).isInstanceOf(InvalidFieldException.class)
                .hasMessage(CleanupMonth.INVALID);
        verifyNoInteractions(data);
    }

    @Test
    @DisplayName("nome do ZIP: backup-caixa-umadjo-anexos-ate-AAAA-MM.zip")
    void fileName() {
        assertThat(AttachmentBackupService.fileName(YearMonth.of(2026, 5))).isEqualTo(FILE_NAME);
    }
}
