package com.umadjo.api.domain.settings.mapper;

import org.springframework.stereotype.Component;

import com.umadjo.api.domain.settings.dto.CashSettingsResponse;
import com.umadjo.api.domain.settings.entity.CashSettings;

@Component
public class CashSettingsMapper {

    public CashSettingsResponse toResponse(CashSettings settings) {
        return new CashSettingsResponse(settings.getOpeningBalanceCents(), settings.getUpdatedAt());
    }
}
