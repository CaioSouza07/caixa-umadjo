package com.umadjo.api.domain.canteen.dto;

import java.util.UUID;

public record DebtorSuggestionResponse(UUID id, String name, long openCents) {}
