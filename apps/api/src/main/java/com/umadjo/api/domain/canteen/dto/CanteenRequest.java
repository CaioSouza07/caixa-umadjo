package com.umadjo.api.domain.canteen.dto;

import java.time.LocalDate;
import java.util.List;

import com.umadjo.api.domain.canteen.mapper.CanteenText;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record CanteenRequest(

    @NotBlank(message = "Informe o nome do evento.")
    @Size(max = 80, message = "O nome do evento pode ter no máximo 80 caracteres.")
    String name,

    @NotNull(message = "Informe a data da cantina.")
    @PastOrPresent(message = "A data não pode ser no futuro.")
    LocalDate date,

    @Min(value = 0, message = "O valor recebido não pode ser negativo.")
    @Max(value = 999_999_999, message = "O valor máximo é R$ 9.999.999,99.")
    Long receivedCents,

    List<@NotNull(message = "Fiado inválido.") @Valid FiadoRequest> fiados
) {

    public CanteenRequest {
        name = CanteenText.normalize(name);
        if (receivedCents == null) {
            receivedCents = 0L;
        }
        if (fiados == null) {
            fiados = List.of();
        }
    }

    @AssertTrue(message = "Informe o valor recebido ou adicione pelo menos um fiado.")
    public boolean isReceivedOrFiados() {
        return receivedCents != 0 || !fiados.isEmpty();
    }
}
