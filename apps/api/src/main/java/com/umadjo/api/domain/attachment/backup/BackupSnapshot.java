package com.umadjo.api.domain.attachment.backup;

import java.time.YearMonth;
import java.util.List;

import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse;

public record BackupSnapshot(YearMonth firstMonth, YearMonth untilMonth, List<BackupTransaction> transactions,
        TransactionSummaryResponse summary) {

    public BackupSnapshot {
        transactions = List.copyOf(transactions);
    }

    public List<BackupTransaction> withStoredReceipt() {
        return transactions.stream().filter(BackupTransaction::hasStoredReceipt).toList();
    }
}
