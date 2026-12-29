package com.umadjo.api.domain.user.dto;

import com.umadjo.api.domain.user.entity.UserRole;
import com.umadjo.api.infra.validation.StrongPassword;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(

    @NotBlank(message = "Nome é obrigatório")
    @Size(max = 150, message = "Nome pode ter no máximo 150 caracteres")
    String name,

    @NotBlank(message = "E-mail é obrigatório")
    @Email(message = "Formato de e-mail inválido")
    @Size(max = 254, message = "E-mail pode ter no máximo 254 caracteres")
    String email,

    @NotBlank(message = "Senha é obrigatória")
    @StrongPassword
    String password,

    // Opcional: quando não informado, o usuário é criado como COMMON
    UserRole role
) {

    @Override
    public String toString() {
        return "CreateUserRequest[name=" + name + ", email=" + email + ", password=***, role=" + role + "]";
    }
}
