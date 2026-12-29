package com.umadjo.api.domain.canteen.dto;

import com.umadjo.api.domain.canteen.entity.Fiado;
import com.umadjo.api.domain.canteen.mapper.CanteenText;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FiadoRequest(

    @NotBlank(message = "Informe o nome de quem pegou fiado.")
    @Size(max = 80, message = "O nome pode ter no máximo 80 caracteres.")
    String debtorName,

    @Size(max = 80, message = "A descrição pode ter no máximo 80 caracteres.")
    String description,

    @NotNull(message = "Informe o valor do fiado.")
    @Min(value = 1, message = "Informe o valor do fiado.")
    @Max(value = 999_999_999, message = "O valor máximo é R$ 9.999.999,99.")
    Long amountCents
) {

    public FiadoRequest {
        debtorName = CanteenText.normalize(debtorName);
        description = CanteenText.normalize(description);
        if (description == null || description.isEmpty()) {
            description = Fiado.DEFAULT_DESCRIPTION;
        }
    }
}
