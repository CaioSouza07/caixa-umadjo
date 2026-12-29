package com.umadjo.api.domain.canteen.dto;

import java.util.UUID;

public record DebtorItemResponse(UUID id, String name, long openCents, long openCount, long canteenCount) {}
