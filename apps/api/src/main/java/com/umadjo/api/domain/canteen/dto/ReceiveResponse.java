package com.umadjo.api.domain.canteen.dto;

import java.util.UUID;

public record ReceiveResponse(UUID transactionId, long amountCents) {}
