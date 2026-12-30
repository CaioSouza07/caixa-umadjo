package com.umadjo.api.domain.attachment.dto;

public record CleanupPreviewResponse(String until, long count, long bytes, String firstMonth, String lastMonth,
        long transactionCount) {
}
