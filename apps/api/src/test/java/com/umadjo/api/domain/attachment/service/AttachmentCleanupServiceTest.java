package com.umadjo.api.domain.attachment.service;

import static com.umadjo.api.domain.attachment.repository.AttachmentTotalsFixtures.archivable;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.umadjo.api.domain.attachment.dto.CleanupHistoryResponse;
import com.umadjo.api.domain.attachment.dto.CleanupRequest;
import com.umadjo.api.domain.attachment.dto.CleanupResponse;
import com.umadjo.api.domain.attachment.entity.AttachmentBackup;
import com.umadjo.api.domain.attachment.entity.AttachmentBackupStatus;
import com.umadjo.api.domain.attachment.entity.AttachmentCleanup;
import com.umadjo.api.domain.attachment.repository.AttachmentBackupRepository;
import com.umadjo.api.domain.attachment.repository.AttachmentCleanupRepository;
import com.umadjo.api.domain.attachment.repository.AttachmentRepository;
import com.umadjo.api.infra.exception.exceptions.BackupNotFoundException;
import com.umadjo.api.infra.exception.exceptions.BackupNotUsableException;
import com.umadjo.api.infra.exception.exceptions.InvalidFieldException;
import com.umadjo.api.infra.exception.exceptions.StorageException;
import com.umadjo.api.infra.storage.AttachmentStorage;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class AttachmentCleanupServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-10T15:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, TimeConfig.ZONE);
    private static final String FILE_NAME = "backup-caixa-umadjo-anexos-ate-2026-05.zip";

    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private AttachmentBackupRepository backupRepository;
    @Mock
    private AttachmentCleanupRepository cleanupRepository;
    @Mock
    private AttachmentStorage storage;

    private AttachmentCleanupService service;
    private AttachmentBackup backup;

    @BeforeEach
    void setUp() {
        service = new AttachmentCleanupService(attachmentRepository, backupRepository, cleanupRepository, storage, CLOCK);
        backup = new AttachmentBackup();
        backup.setId(UUID.randomUUID());
        backup.setFileName(FILE_NAME);
        backup.setFirstMonth(LocalDate.of(2025, 12, 1));
        backup.setUntilMonth(LocalDate.of(2026, 5, 1));
        backup.setStatus(AttachmentBackupStatus.READY);
        backup.setCreatedAt(NOW.minus(Duration.ofHours(1)));
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    private static void complete(int status) {
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        if (status == TransactionSynchronization.STATUS_COMMITTED) {
            synchronizations.forEach(TransactionSynchronization::afterCommit);
        }
        synchronizations.forEach(synchronization -> synchronization.afterCompletion(status));
    }

    private CleanupRequest request(String confirmation) {
        return new CleanupRequest(backup.getId(), confirmation);
    }

    @Test
    @DisplayName("arquiva só os anexos do backup ainda guardados, marca USED, grava o histórico e apaga os arquivos depois do commit")
    void cleanup() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        when(backupRepository.findByIdForUpdate(backup.getId())).thenReturn(Optional.of(backup));
        when(attachmentRepository.lockArchivable(backup.getId()))
                .thenReturn(List.of(archivable(first, "2026/01/a.pdf", 1000), archivable(second, "2026/05/b.png", 2500)));
        when(attachmentRepository.archiveFromBackup(backup.getId(), FILE_NAME)).thenReturn(2);

        CleanupResponse response = service.cleanup(request("limpar anexos"), "Admin");

        assertThat(response).isEqualTo(new CleanupResponse(2, 3500, FILE_NAME));
        assertThat(backup.getStatus()).isEqualTo(AttachmentBackupStatus.USED);
        var order = inOrder(backupRepository, attachmentRepository);
        order.verify(backupRepository).findByIdForUpdate(backup.getId());
        order.verify(attachmentRepository).lockArchivable(backup.getId());
        order.verify(attachmentRepository).archiveFromBackup(backup.getId(), FILE_NAME);
        var cleanup = ArgumentCaptor.forClass(AttachmentCleanup.class);
        verify(cleanupRepository).save(cleanup.capture());
        assertThat(cleanup.getValue().getAttachmentCount()).isEqualTo(2);
        assertThat(cleanup.getValue().getBytesFreed()).isEqualTo(3500);
        assertThat(cleanup.getValue().getBackupFileName()).isEqualTo(FILE_NAME);
        assertThat(cleanup.getValue().getFirstMonth()).isEqualTo(LocalDate.of(2025, 12, 1));
        assertThat(cleanup.getValue().getUntilMonth()).isEqualTo(LocalDate.of(2026, 5, 1));
        assertThat(cleanup.getValue().getPerformedByName()).isEqualTo("Admin");
        assertThat(cleanup.getValue().getCreatedAt()).isEqualTo(NOW);
        verifyNoInteractions(storage);

        complete(TransactionSynchronization.STATUS_COMMITTED);

        verify(storage).delete("2026/01/a.pdf");
        verify(storage).delete("2026/05/b.png");
    }

    @Test
    @DisplayName("rollback: nenhum arquivo é apagado do storage")
    void rollback() {
        when(backupRepository.findByIdForUpdate(backup.getId())).thenReturn(Optional.of(backup));
        when(attachmentRepository.lockArchivable(backup.getId())).thenReturn(List.of(archivable(UUID.randomUUID(), "k", 10)));
        when(attachmentRepository.archiveFromBackup(backup.getId(), FILE_NAME)).thenReturn(1);

        service.cleanup(request("LIMPAR ANEXOS"), "Admin");
        complete(TransactionSynchronization.STATUS_ROLLED_BACK);

        verifyNoInteractions(storage);
    }

    @Test
    @DisplayName("falha ao apagar um arquivo depois do commit: só aviso no log, os demais continuam")
    void deleteFailureIsLogged() {
        when(backupRepository.findByIdForUpdate(backup.getId())).thenReturn(Optional.of(backup));
        when(attachmentRepository.lockArchivable(backup.getId()))
                .thenReturn(List.of(archivable(UUID.randomUUID(), "k1", 10), archivable(UUID.randomUUID(), "k2", 10)));
        when(attachmentRepository.archiveFromBackup(backup.getId(), FILE_NAME)).thenReturn(2);
        doThrow(new StorageException("rede")).when(storage).delete("k1");

        service.cleanup(request("LIMPAR ANEXOS"), "Admin");

        assertThatCode(() -> complete(TransactionSynchronization.STATUS_COMMITTED)).doesNotThrowAnyException();
        verify(storage).delete("k2");
    }

    @Test
    @DisplayName("nenhum anexo do backup ainda guardado (trocados ou excluídos depois): 200 com zero, backup USED")
    void nothingLeft() {
        when(backupRepository.findByIdForUpdate(backup.getId())).thenReturn(Optional.of(backup));
        when(attachmentRepository.lockArchivable(backup.getId())).thenReturn(List.of());

        assertThat(service.cleanup(request("LIMPAR ANEXOS"), "Admin")).isEqualTo(new CleanupResponse(0, 0, FILE_NAME));

        assertThat(backup.getStatus()).isEqualTo(AttachmentBackupStatus.USED);
        verify(attachmentRepository, never()).archiveFromBackup(any(), anyString());
        complete(TransactionSynchronization.STATUS_COMMITTED);
        verifyNoInteractions(storage);
    }

    @Test
    @DisplayName("confirmação errada: 400 em confirmation antes de olhar o backup")
    void wrongConfirmation() {
        for (String confirmation : new String[] { null, "", "limpar", "APAGAR ANEXOS" }) {
            assertThatThrownBy(() -> service.cleanup(request(confirmation), "Admin"))
                    .isInstanceOfSatisfying(InvalidFieldException.class, ex -> {
                        assertThat(ex.getField()).isEqualTo("confirmation");
                        assertThat(ex.getMessage()).isEqualTo("Digite LIMPAR ANEXOS para confirmar.");
                    });
        }
        verifyNoInteractions(backupRepository, attachmentRepository, cleanupRepository, storage);
    }

    @Test
    @DisplayName("sem backupId: 400 em backupId; backupId inexistente: 404")
    void missingOrUnknownBackup() {
        assertThatThrownBy(() -> service.cleanup(new CleanupRequest(null, "LIMPAR ANEXOS"), "Admin"))
                .isInstanceOfSatisfying(InvalidFieldException.class, ex -> assertThat(ex.getField()).isEqualTo("backupId"));

        UUID unknown = UUID.randomUUID();
        when(backupRepository.findByIdForUpdate(unknown)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.cleanup(new CleanupRequest(unknown, "LIMPAR ANEXOS"), "Admin"))
                .isInstanceOf(BackupNotFoundException.class)
                .hasMessage("Backup não encontrado");
        verifyNoInteractions(attachmentRepository, cleanupRepository);
    }

    @Test
    @DisplayName("backup USED ou DISCARDED: 409 sem arquivar nada")
    void notReady() {
        when(backupRepository.findByIdForUpdate(backup.getId())).thenReturn(Optional.of(backup));
        for (AttachmentBackupStatus status : new AttachmentBackupStatus[] { AttachmentBackupStatus.USED, AttachmentBackupStatus.DISCARDED }) {
            backup.setStatus(status);
            assertThatThrownBy(() -> service.cleanup(request("LIMPAR ANEXOS"), "Admin"))
                    .as(status.name())
                    .isInstanceOf(BackupNotUsableException.class)
                    .hasMessage("Backup expirado ou já usado. Gere outro.");
        }
        verifyNoInteractions(attachmentRepository, cleanupRepository, storage);
    }

    @Test
    @DisplayName("validade de 24 h: com exatamente 24 h já é expirado (409); com 24 h menos 1 µs ainda vale")
    void expiry() {
        when(backupRepository.findByIdForUpdate(backup.getId())).thenReturn(Optional.of(backup));
        backup.setCreatedAt(NOW.minus(Duration.ofHours(24)));
        assertThatThrownBy(() -> service.cleanup(request("LIMPAR ANEXOS"), "Admin")).isInstanceOf(BackupNotUsableException.class);
        verifyNoInteractions(attachmentRepository);

        backup.setCreatedAt(NOW.minus(Duration.ofHours(24)).plusNanos(1000));
        when(attachmentRepository.lockArchivable(backup.getId())).thenReturn(List.of());
        assertThat(service.cleanup(request("LIMPAR ANEXOS"), "Admin").count()).isZero();
    }

    @Test
    @DisplayName("histórico: mais recente primeiro, com untilMonth e firstMonth em AAAA-MM")
    void history() {
        UUID id = UUID.randomUUID();
        Instant created = Instant.parse("2026-12-03T13:00:00Z");
        when(cleanupRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(new AttachmentCleanup(id, FILE_NAME,
                LocalDate.of(2025, 12, 1), LocalDate.of(2026, 5, 1), 12, 3_355_443, "Caio", created)));

        assertThat(service.history()).containsExactly(
                new CleanupHistoryResponse(id, created, "Caio", 12, "2026-05", "2025-12", 3_355_443, FILE_NAME));
    }
}
