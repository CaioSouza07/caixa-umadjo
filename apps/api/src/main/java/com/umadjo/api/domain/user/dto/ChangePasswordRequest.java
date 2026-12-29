package com.umadjo.api.domain.user.dto;

import com.umadjo.api.infra.validation.StrongPassword;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ChangePasswordRequest(

    @NotBlank(message = "Informe a senha atual.")
    String currentPassword,

    @NotNull(message = ChangePasswordRequest.NEW_TOO_SHORT)
    @StrongPassword(
        tooShortMessage = ChangePasswordRequest.NEW_TOO_SHORT,
        lettersAndDigitsMessage = "A nova senha precisa ter letras e números.")
    String newPassword
) {

    public static final String NEW_TOO_SHORT = "A nova senha precisa ter pelo menos 8 caracteres.";

    @Override
    public String toString() {
        return "ChangePasswordRequest[currentPassword=***, newPassword=***]";
    }
}
