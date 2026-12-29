package com.umadjo.api.domain.transaction.dto;

import java.util.UUID;

public record ReceiptResponse(UUID id, String fileName, String contentType, long sizeBytes, String archivedIn) {}
