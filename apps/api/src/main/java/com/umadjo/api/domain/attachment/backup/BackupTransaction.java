package com.umadjo.api.domain.attachment.backup;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.umadjo.api.domain.transaction.entity.TransactionType;

public record BackupTransaction(UUID id, LocalDate date, String description, TransactionType type, long amountCents,
        Instant createdAt, BackupReceipt receipt) {

    public boolean isIncome() {
        return type != TransactionType.OUT;
    }

    public boolean hasStoredReceipt() {
        return receipt != null && receipt.isStored();
    }
}
