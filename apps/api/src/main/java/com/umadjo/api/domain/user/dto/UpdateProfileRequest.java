package com.umadjo.api.domain.user.dto;

import com.umadjo.api.domain.user.mapper.UserNameNormalizer;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(

    @NotNull(message = UpdateProfileRequest.NAME_TOO_SHORT)
    @Size(min = 2, message = UpdateProfileRequest.NAME_TOO_SHORT)
    @Size(max = 40, message = UpdateProfileRequest.NAME_TOO_LONG)
    String name
) {

    public static final String NAME_TOO_SHORT = "O nome precisa ter pelo menos 2 letras.";
    public static final String NAME_TOO_LONG = "O nome pode ter no máximo 40 caracteres.";

    public UpdateProfileRequest {
        name = UserNameNormalizer.normalize(name);
    }
}
