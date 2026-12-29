package com.umadjo.api.domain.canteen.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CanteenDetailResponse(
    UUID id,
    String name,
    LocalDate date,
    long receivedCents,
    long openFiadosCents,
    long totalCents,
    long openCount,
    long resolvedCount,
    List<CanteenFiadoResponse> fiados
) {}
