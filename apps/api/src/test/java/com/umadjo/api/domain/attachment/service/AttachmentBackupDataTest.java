package com.umadjo.api.domain.attachment.service;

import static com.umadjo.api.domain.attachment.repository.AttachmentTotalsFixtures.candidates;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.umadjo.api.domain.attachment.backup.BackupEntry;
import com.umadjo.api.domain.attachment.backup.BackupSnapshot;
import com.umadjo.api.domain.attachment.backup.BackupTransaction;
import com.umadjo.api.domain.attachment.entity.Attachment;
import com.umadjo.api.domain.attachment.entity.AttachmentBackup;
import com.umadjo.api.domain.attachment.entity.AttachmentBackupStatus;
import com.umadjo.api.domain.attachment.repository.AttachmentBackupRepository;
import com.umadjo.api.domain.attachment.repository.AttachmentRepository;
import com.umadjo.api.domain.settings.service.CashSettingsService;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.repository.MonthlyTotals;
import com.umadjo.api.domain.transaction.repository.TransactionRepository;
import com.umadjo.api.domain.transaction.service.MonthRange;
import com.umadjo.api.domain.transaction.service.TransactionSummaryCalculator;
import com.umadjo.api.infra.exception.exceptions.InvalidFieldException;

@ExtendWith(MockitoExtension.class)
class AttachmentBackupDataTest {

    private static final Instant CREATED = Instant.parse("2026-01-10T12:00:00Z");

    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private AttachmentBackupRepository backupRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private CashSettingsService cashSettingsService;

    @InjectMocks
    private AttachmentBackupData data;

    private static Transaction transaction(LocalDate date, Attachment receipt) {
        return new Transaction(UUID.randomUUID(), date, "Lançamento", "lancamento", TransactionType.OUT, TransactionOrigin.MANUAL,
                1500, CREATED, CREATED, receipt);
    }

    @Test
    @DisplayName("snapshot: lê de firstMonth (o comprovante guardado mais antigo) até o fim de until, com o resumo igual ao da API")
    void snapshot() {
        LocalDate end = LocalDate.of(2026, 5, 31);
        Attachment stored = new Attachment(UUID.randomUUID(), "2026/01/a.pdf", "a.pdf", "application/pdf", 10, null, CREATED);
        Attachment archived = new Attachment(UUID.randomUUID(), null, "b.pdf", "application/pdf", 20, "backup-velho.zip", CREATED);
        when(attachmentRepository.findCleanupCandidates(end)).thenReturn(candidates(1, 10, "2026-01", "2026-01"));
        when(transactionRepository.findAllWithReceiptBetween(LocalDate.of(2026, 1, 1), end)).thenReturn(List.of(
                transaction(LocalDate.of(2026, 1, 10), stored),
                transaction(LocalDate.of(2026, 2, 10), archived),
                transaction(LocalDate.of(2026, 3, 10), null)));
        when(cashSettingsService.getOpeningBalanceCents()).thenReturn(1000L);
        when(transactionRepository.sumBalanceBefore(LocalDate.of(2026, 1, 1))).thenReturn(500L);
        when(transactionRepository.sumBalance()).thenReturn(-3000L);
        List<MonthlyTotals> monthly = List.of();
        when(transactionRepository.sumByMonth(LocalDate.of(2026, 1, 1), end)).thenReturn(monthly);

        BackupSnapshot snapshot = data.snapshot(YearMonth.of(2026, 5));

        assertThat(snapshot.firstMonth()).isEqualTo(YearMonth.of(2026, 1));
        assertThat(snapshot.untilMonth()).isEqualTo(YearMonth.of(2026, 5));
        assertThat(snapshot.transactions()).hasSize(3);
        assertThat(snapshot.withStoredReceipt()).extracting(t -> t.receipt().attachmentId()).containsExactly(stored.getId());
        BackupTransaction archivedTransaction = snapshot.transactions().get(1);
        assertThat(archivedTransaction.receipt().archivedIn()).isEqualTo("backup-velho.zip");
        assertThat(snapshot.transactions().get(2).receipt()).isNull();
        TransactionSummaryResponse expected = TransactionSummaryCalculator.calculate(
                new MonthRange(YearMonth.of(2026, 1), YearMonth.of(2026, 5)), 1500, -2000, monthly, List.of());
        assertThat(snapshot.summary()).isEqualTo(expected);
    }

    @Test
    @DisplayName("snapshot sem comprovante a limpar: 400 em until 'Não há anexos até esse mês.'")
    void snapshotEmpty() {
        when(attachmentRepository.findCleanupCandidates(LocalDate.of(2026, 5, 31))).thenReturn(candidates(0, 0, null, null));

        assertThatThrownBy(() -> data.snapshot(YearMonth.of(2026, 5)))
                .isInstanceOfSatisfying(InvalidFieldException.class, ex -> {
                    assertThat(ex.getField()).isEqualTo("until");
                    assertThat(ex.getMessage()).isEqualTo("Não há anexos até esse mês.");
                });
        verifyNoInteractions(transactionRepository, cashSettingsService);
    }

    @Test
    @DisplayName("register: trava o registro, descarta o READY anterior e salva o novo READY com a lista exata de anexos")
    void register() {
        when(backupRepository.save(any(AttachmentBackup.class))).thenAnswer(invocation -> invocation.getArgument(0));
        BackupSnapshot snapshot = new BackupSnapshot(YearMonth.of(2025, 12), YearMonth.of(2026, 5), List.of(), null);
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        List<BackupEntry> entries = List.of(new BackupEntry(first, "a", 10, "a".repeat(64)), new BackupEntry(second, "b", 20, "b".repeat(64)));

        AttachmentBackup backup = data.register(snapshot, entries, "backup.zip", 999, "f".repeat(64), "Admin", CREATED);

        var order = inOrder(backupRepository);
        order.verify(backupRepository).lockRegistration(AttachmentBackupRepository.REGISTRATION_LOCK);
        order.verify(backupRepository).discardReady();
        order.verify(backupRepository).save(backup);
        assertThat(backup.getStatus()).isEqualTo(AttachmentBackupStatus.READY);
        assertThat(backup.getFirstMonth()).isEqualTo(LocalDate.of(2025, 12, 1));
        assertThat(backup.getUntilMonth()).isEqualTo(LocalDate.of(2026, 5, 1));
        assertThat(backup.getAttachmentCount()).isEqualTo(2);
        assertThat(backup.getSizeBytes()).isEqualTo(999);
        assertThat(backup.getCreatedByName()).isEqualTo("Admin");
        assertThat(backup.getItems()).extracting(item -> item.getAttachmentId()).containsExactly(first, second);
        assertThat(backup.getItems()).extracting(item -> item.getSha256()).containsExactly("a".repeat(64), "b".repeat(64));
    }
}
