package com.umadjo.api.domain.settings.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.umadjo.api.domain.settings.dto.CashSettingsResponse;
import com.umadjo.api.domain.settings.dto.UpdateCashSettingsRequest;
import com.umadjo.api.domain.settings.entity.CashSettings;
import com.umadjo.api.domain.settings.mapper.CashSettingsMapper;
import com.umadjo.api.domain.settings.repository.CashSettingsRepository;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class CashSettingsServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T15:00:00Z");
    private static final Instant BEFORE = Instant.parse("2026-01-01T00:00:00Z");

    @Mock
    private CashSettingsRepository repository;

    private CashSettingsService service;

    @BeforeEach
    void setUp() {
        service = new CashSettingsService(repository, new CashSettingsMapper(), Clock.fixed(NOW, TimeConfig.ZONE));
    }

    @Test
    @DisplayName("get: lê a linha única")
    void get() {
        when(repository.findById(CashSettings.SINGLETON_ID)).thenReturn(Optional.of(new CashSettings((short) 1, 35000, BEFORE)));

        assertThat(service.get()).isEqualTo(new CashSettingsResponse(35000, BEFORE));
        assertThat(service.getOpeningBalanceCents()).isEqualTo(35000);
    }

    @Test
    @DisplayName("update: troca o saldo, aceita negativo e atualiza updatedAt pelo Clock")
    void update() {
        var settings = new CashSettings((short) 1, 0, BEFORE);
        when(repository.findById(CashSettings.SINGLETON_ID)).thenReturn(Optional.of(settings));
        when(repository.save(any(CashSettings.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.update(new UpdateCashSettingsRequest(-12345L));

        assertThat(response).isEqualTo(new CashSettingsResponse(-12345, NOW));
        verify(repository).save(settings);
    }

    @Test
    @DisplayName("update: updatedAt truncado em microssegundos")
    void updateTruncatesToMicros() {
        service = new CashSettingsService(repository, new CashSettingsMapper(),
                Clock.fixed(Instant.parse("2026-11-20T15:00:00.123456789Z"), TimeConfig.ZONE));
        when(repository.findById(CashSettings.SINGLETON_ID)).thenReturn(Optional.of(new CashSettings((short) 1, 0, BEFORE)));
        when(repository.save(any(CashSettings.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.update(new UpdateCashSettingsRequest(1L)).updatedAt()).isEqualTo(Instant.parse("2026-11-20T15:00:00.123456Z"));
    }

    @Test
    @DisplayName("sem a linha criada pela migration: erro interno")
    void missingRow() {
        when(repository.findById(CashSettings.SINGLETON_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get()).isInstanceOf(IllegalStateException.class);
    }
}
