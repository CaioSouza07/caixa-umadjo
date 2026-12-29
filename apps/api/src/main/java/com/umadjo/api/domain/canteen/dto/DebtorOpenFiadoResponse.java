package com.umadjo.api.domain.canteen.dto;

import java.time.LocalDate;
import java.util.UUID;

public record DebtorOpenFiadoResponse(
    UUID id,
    UUID canteenId,
    String canteenName,
    LocalDate canteenDate,
    String description,
    long amountCents
) {}
