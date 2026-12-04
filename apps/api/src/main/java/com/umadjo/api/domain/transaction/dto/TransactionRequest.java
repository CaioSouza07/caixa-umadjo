package com.umadjo.api.domain.transaction.dto;

import java.time.LocalDate;

import com.umadjo.api.domain.transaction.mapper.DescriptionNormalizer;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TransactionRequest(

    @NotNull(message = "Informe a data do lançamento.")
    @PastOrPresent(message = "A data não pode ser no futuro.")
    LocalDate date,

    @NotBlank(message = "Informe a descrição do lançamento.")
    @Size(max = 120, message = "A descrição pode ter no máximo 120 caracteres.")
    String description,

    @NotNull(message = "Tipo deve ser IN ou OUT.")
    @Pattern(regexp = "IN|OUT", message = "Tipo deve ser IN ou OUT.")
    String type,

    @NotNull(message = "Informe um valor maior que zero.")
    @Min(value = 1, message = "Informe um valor maior que zero.")
    @Max(value = 999_999_999, message = "O valor máximo é R$ 9.999.999,99.")
    Long amountCents
) {

    public TransactionRequest {
        description = DescriptionNormalizer.normalize(description);
    }
}
