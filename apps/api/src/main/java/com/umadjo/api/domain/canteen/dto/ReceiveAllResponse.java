package com.umadjo.api.domain.canteen.dto;

import java.util.UUID;

public record ReceiveAllResponse(UUID transactionId, long amountCents, int count) {}
