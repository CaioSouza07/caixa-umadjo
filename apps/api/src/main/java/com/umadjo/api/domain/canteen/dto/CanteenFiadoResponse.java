package com.umadjo.api.domain.canteen.dto;

import java.time.Instant;
import java.util.UUID;

import com.umadjo.api.domain.canteen.entity.FiadoStatus;

public record CanteenFiadoResponse(
    UUID id,
    UUID debtorId,
    String debtorName,
    String description,
    long amountCents,
    FiadoStatus status,
    Instant resolvedAt
) {}
