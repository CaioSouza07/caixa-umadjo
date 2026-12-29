package com.umadjo.api.domain.canteen.dto;

import java.util.List;
import java.util.UUID;

public record DebtorDetailResponse(
    UUID id,
    String name,
    long openCents,
    long paidCents,
    long forgivenCents,
    List<DebtorOpenFiadoResponse> openFiados
) {}
