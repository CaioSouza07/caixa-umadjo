package com.umadjo.api.domain.canteen.dto;

import java.util.List;

public record DebtorListResponse(DebtorSummaryResponse summary, List<DebtorItemResponse> items) {}
