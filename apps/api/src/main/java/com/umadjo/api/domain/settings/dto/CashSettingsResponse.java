package com.umadjo.api.domain.settings.dto;

import java.time.Instant;

public record CashSettingsResponse(long openingBalanceCents, Instant updatedAt) {}
