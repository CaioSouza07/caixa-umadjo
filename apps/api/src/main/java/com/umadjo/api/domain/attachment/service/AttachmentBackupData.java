package com.umadjo.api.domain.attachment.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.umadjo.api.domain.attachment.backup.BackupEntry;
import com.umadjo.api.domain.attachment.backup.BackupReceipt;
import com.umadjo.api.domain.attachment.backup.BackupSnapshot;
import com.umadjo.api.domain.attachment.backup.BackupTransaction;
import com.umadjo.api.domain.attachment.entity.Attachment;
import com.umadjo.api.domain.attachment.entity.AttachmentBackup;
import com.umadjo.api.domain.attachment.entity.AttachmentBackupItem;
import com.umadjo.api.domain.attachment.entity.AttachmentBackupStatus;
import com.umadjo.api.domain.attachment.repository.AttachmentBackupRepository;
import com.umadjo.api.domain.attachment.repository.AttachmentRepository;
import com.umadjo.api.domain.attachment.repository.CleanupCandidates;
import com.umadjo.api.domain.settings.service.CashSettingsService;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.repository.TransactionRepository;
import com.umadjo.api.domain.transaction.service.MonthRange;
import com.umadjo.api.domain.transaction.service.TransactionSummaryCalculator;
import com.umadjo.api.infra.exception.exceptions.InvalidFieldException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AttachmentBackupData {

    private final AttachmentRepository attachmentRepository;
    private final AttachmentBackupRepository backupRepository;
    private final TransactionRepository transactionRepository;
    private final CashSettingsService cashSettingsService;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BackupSnapshot snapshot(YearMonth until) {
        LocalDate end = until.atEndOfMonth();
        CleanupCandidates candidates = attachmentRepository.findCleanupCandidates(end);
        if (candidates.getCount() == 0) {
            throw new InvalidFieldException(CleanupMonth.FIELD, CleanupMonth.NOTHING_TO_CLEAN);
        }
        YearMonth first = YearMonth.parse(candidates.getFirstMonth());
        MonthRange range = new MonthRange(first, until);
        List<BackupTransaction> transactions = transactionRepository.findAllWithReceiptBetween(range.startDate(), end).stream()
                .map(AttachmentBackupData::toBackup)
                .toList();
        long openingBalanceCents = cashSettingsService.getOpeningBalanceCents();
        TransactionSummaryResponse summary = TransactionSummaryCalculator.calculate(range,
                openingBalanceCents + transactionRepository.sumBalanceBefore(range.startDate()),
                openingBalanceCents + transactionRepository.sumBalance(),
                transactionRepository.sumByMonth(range.startDate(), end),
                List.of());
        return new BackupSnapshot(first, until, transactions, summary);
    }

    @Transactional
    public AttachmentBackup register(BackupSnapshot snapshot, List<BackupEntry> entries, String fileName, long sizeBytes,
            String sha256, String createdByName, Instant createdAt) {
        backupRepository.lockRegistration(AttachmentBackupRepository.REGISTRATION_LOCK);
        backupRepository.discardReady();
        AttachmentBackup backup = new AttachmentBackup();
        backup.setFirstMonth(snapshot.firstMonth().atDay(1));
        backup.setUntilMonth(snapshot.untilMonth().atDay(1));
        backup.setFileName(fileName);
        backup.setSizeBytes(sizeBytes);
        backup.setSha256(sha256);
        backup.setAttachmentCount(entries.size());
        backup.setTransactionCount(snapshot.transactions().size());
        backup.setStatus(AttachmentBackupStatus.READY);
        backup.setCreatedByName(createdByName);
        backup.setCreatedAt(createdAt);
        entries.forEach(entry -> backup.getItems().add(new AttachmentBackupItem(entry.attachmentId(), entry.sha256())));
        return backupRepository.save(backup);
    }

    private static BackupTransaction toBackup(Transaction transaction) {
        Attachment receipt = transaction.getReceipt();
        BackupReceipt backupReceipt = receipt == null
                ? null
                : new BackupReceipt(receipt.getId(), receipt.getStorageKey(), receipt.getContentType(), receipt.getSizeBytes(),
                        receipt.getArchivedIn());
        return new BackupTransaction(transaction.getId(), transaction.getDate(), transaction.getDescription(),
                transaction.getType(), transaction.getAmountCents(), transaction.getCreatedAt(), backupReceipt);
    }
}
