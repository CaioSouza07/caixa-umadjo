package com.umadjo.api.domain.attachment.backup;

import java.util.Map;
import java.util.UUID;

final class BackupReceiptLabels {

    private final Map<UUID, String> entryNames;

    BackupReceiptLabels(Map<UUID, String> entryNames) {
        this.entryNames = entryNames;
    }

    String of(BackupTransaction transaction) {
        BackupReceipt receipt = transaction.receipt();
        if (receipt == null) {
            return "";
        }
        if (receipt.isStored()) {
            return entryNames.getOrDefault(receipt.attachmentId(), "");
        }
        return receipt.archivedIn() == null ? "Arquivado" : "Arquivado em " + receipt.archivedIn();
    }
}
