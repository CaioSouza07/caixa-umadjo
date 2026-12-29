package com.umadjo.api.domain.canteen.dto;

import java.util.List;

public record CanteenListResponse(int year, CanteenSummaryResponse summary, List<CanteenItemResponse> items) {}
