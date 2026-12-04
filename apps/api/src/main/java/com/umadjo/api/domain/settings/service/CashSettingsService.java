package com.umadjo.api.domain.settings.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.umadjo.api.domain.settings.dto.CashSettingsResponse;
import com.umadjo.api.domain.settings.dto.UpdateCashSettingsRequest;
import com.umadjo.api.domain.settings.entity.CashSettings;
import com.umadjo.api.domain.settings.mapper.CashSettingsMapper;
import com.umadjo.api.domain.settings.repository.CashSettingsRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CashSettingsService {

    private final CashSettingsRepository repository;
    private final CashSettingsMapper mapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public CashSettingsResponse get() {
        return mapper.toResponse(load());
    }

    @Transactional(readOnly = true)
    public long getOpeningBalanceCents() {
        return load().getOpeningBalanceCents();
    }

    @Transactional
    public CashSettingsResponse update(UpdateCashSettingsRequest request) {
        CashSettings settings = load();
        settings.setOpeningBalanceCents(request.openingBalanceCents());
        settings.setUpdatedAt(now());
        return mapper.toResponse(repository.save(settings));
    }

    private CashSettings load() {
        return repository.findById(CashSettings.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("Linha de cash_settings ausente"));
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }
}
