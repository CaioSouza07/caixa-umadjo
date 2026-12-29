package com.umadjo.api.domain.transaction.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;

public record TransactionResponse(
    UUID id,
    LocalDate date,
    String description,
    TransactionType type,
    TransactionOrigin origin,
    long amountCents,
    Instant createdAt,
    Instant updatedAt,
    ReceiptResponse receipt,
    UUID canteenId
) {}
