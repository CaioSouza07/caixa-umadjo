package com.umadjo.api.domain.canteen.dto;

import java.time.LocalDate;
import java.util.UUID;

public record CanteenItemResponse(
    UUID id,
    String name,
    LocalDate date,
    long receivedCents,
    long openFiadosCents,
    long totalCents,
    long openCount,
    long resolvedCount
) {}
