package com.umadjo.api.domain.settings.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateCashSettingsRequest(

    @NotNull(message = "Informe o saldo de abertura.")
    @Min(value = -999_999_999, message = "O saldo de abertura deve ficar entre -R$ 9.999.999,99 e R$ 9.999.999,99.")
    @Max(value = 999_999_999, message = "O saldo de abertura deve ficar entre -R$ 9.999.999,99 e R$ 9.999.999,99.")
    Long openingBalanceCents
) {}
