package com.umadjo.api.domain.user.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.umadjo.api.domain.user.dto.ChangePasswordRequest;
import com.umadjo.api.domain.user.dto.UpdateProfileRequest;
import com.umadjo.api.domain.user.dto.UserResponse;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.entity.UserRole;
import com.umadjo.api.domain.user.repository.UserRepository;
import com.umadjo.api.domain.user.service.UserService;
import com.umadjo.api.infra.authentication.config.SecurityConfig;
import com.umadjo.api.infra.authentication.config.SecurityErrorHandler;
import com.umadjo.api.infra.authentication.service.TokenService;
import com.umadjo.api.infra.exception.exceptions.InvalidPasswordException;

@WebMvcTest(UserController.class)
@Import({ SecurityConfig.class, SecurityErrorHandler.class })
@TestPropertySource(properties = "api.security.cors.origins=http://localhost:5173")
class UserControllerTest {

    private static final UUID COMMON_ID = UUID.fromString("00000000-0000-0000-0000-00000000000c");
    private static final String TOO_LONG =
            "Senha muito longa: máximo de 72 bytes (letras sem acento ocupam 1 byte; letras acentuadas e emojis, de 2 a 4)";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UserService service;
    @MockitoBean
    private TokenService tokenService;
    @MockitoBean
    private UserRepository userRepository;

    private static User user(UUID id, String email, UserRole role, boolean active) {
        User user = new User();
        user.setId(id);
        user.setName("Comum");
        user.setEmail(email);
        user.setPassword("$2a$10$hash-que-nao-pode-vazar");
        user.setRole(role);
        user.setActive(active);
        return user;
    }

    @BeforeEach
    void setUp() {
        when(tokenService.validateToken("token-comum")).thenReturn("comum@teste.com");
        when(tokenService.validateToken("token-sumido")).thenReturn("sumido@teste.com");
        when(tokenService.validateToken("token-desativado")).thenReturn("off@teste.com");
        when(userRepository.findByEmail("comum@teste.com"))
                .thenReturn(Optional.of(user(COMMON_ID, "comum@teste.com", UserRole.COMMON, true)));
        when(userRepository.findByEmail("sumido@teste.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("off@teste.com"))
                .thenReturn(Optional.of(user(UUID.randomUUID(), "off@teste.com", UserRole.ADMIN, false)));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.header("Authorization", "Bearer token-comum").contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    @DisplayName("GET /users/me: 200 com id, nome, e-mail e role do usuário do token, sem senha nem hash")
    void getMe() throws Exception {
        when(service.getCurrent(COMMON_ID)).thenReturn(new UserResponse(COMMON_ID, "Comum", "comum@teste.com", UserRole.COMMON));

        mvc.perform(get("/users/me").header("Authorization", "Bearer token-comum"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(COMMON_ID.toString()))
                .andExpect(jsonPath("$.name").value("Comum"))
                .andExpect(jsonPath("$.email").value("comum@teste.com"))
                .andExpect(jsonPath("$.role").value("COMMON"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(content().string(not(containsString("$2a$"))));
    }

    @Test
    @DisplayName("sem token: 401 nas três rotas e o service nem é chamado")
    void withoutToken() throws Exception {
        mvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
        mvc.perform(patch("/users/me").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Tesouraria\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/users/me/password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Admin@123\",\"newPassword\":\"caixa2026\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("token de usuário apagado ou desativado: 401, como nas demais rotas")
    void tokenOfMissingOrDisabledUser() throws Exception {
        for (String token : new String[] { "token-sumido", "token-desativado" }) {
            mvc.perform(get("/users/me").header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Token inválido, expirado ou ausente"));
        }
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("usuário apagado entre o filtro e o service: 401")
    void userRemovedDuringRequest() throws Exception {
        when(service.getCurrent(COMMON_ID)).thenThrow(new AuthenticationCredentialsNotFoundException("sumiu"));

        mvc.perform(get("/users/me").header("Authorization", "Bearer token-comum"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("PATCH /users/me: 200 com o usuário atualizado, nome normalizado antes do service")
    void patchMe() throws Exception {
        when(service.updateProfile(eq(COMMON_ID), any()))
                .thenReturn(new UserResponse(COMMON_ID, "Tesouraria UMADJO", "comum@teste.com", UserRole.COMMON));

        mvc.perform(json(patch("/users/me"), "{\"name\":\"  Tesouraria   UMADJO \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Tesouraria UMADJO"))
                .andExpect(jsonPath("$.email").value("comum@teste.com"))
                .andExpect(jsonPath("$.role").value("COMMON"))
                .andExpect(jsonPath("$.password").doesNotExist());
        verify(service).updateProfile(COMMON_ID, new UpdateProfileRequest("Tesouraria UMADJO"));
    }

    @Test
    @DisplayName("PATCH /users/me ignora id, e-mail e role do corpo: o usuário vem do token")
    void patchIgnoresIdentityFields() throws Exception {
        when(service.updateProfile(eq(COMMON_ID), any()))
                .thenReturn(new UserResponse(COMMON_ID, "Tesouraria", "comum@teste.com", UserRole.COMMON));

        mvc.perform(json(patch("/users/me"), """
                        {"name":"Tesouraria","id":"00000000-0000-0000-0000-0000000000aa",
                         "email":"outro@teste.com","role":"ADMIN","password":"caixa2026"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("comum@teste.com"))
                .andExpect(jsonPath("$.role").value("COMMON"));
        verify(service).updateProfile(COMMON_ID, new UpdateProfileRequest("Tesouraria"));
    }

    @Test
    @DisplayName("PATCH /users/me com nome curto, ausente ou longo: 400 com details em name")
    void patchInvalidName() throws Exception {
        for (String body : new String[] { "{\"name\":\" A \"}", "{}", "{\"name\":\"\"}" }) {
            mvc.perform(json(patch("/users/me"), body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Dados inválidos"))
                    .andExpect(jsonPath("$.details.length()").value(1))
                    .andExpect(jsonPath("$.details[0].field").value("name"))
                    .andExpect(jsonPath("$.details[0].message").value("O nome precisa ter pelo menos 2 letras."));
        }
        mvc.perform(json(patch("/users/me"), "{\"name\":\"" + "A".repeat(41) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("name"))
                .andExpect(jsonPath("$.details[0].message").value("O nome pode ter no máximo 40 caracteres."));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("PUT /users/me/password: 204 sem corpo")
    void changePassword() throws Exception {
        mvc.perform(json(put("/users/me/password"), "{\"currentPassword\":\"Admin@123\",\"newPassword\":\"caixa2026\"}"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(service).changePassword(COMMON_ID, new ChangePasswordRequest("Admin@123", "caixa2026"));
    }

    @Test
    @DisplayName("PUT /users/me/password com formato inválido: 400 com details e o service nem é chamado")
    void changePasswordInvalidFormat() throws Exception {
        mvc.perform(json(put("/users/me/password"), "{\"newPassword\":\"caixa2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("currentPassword"))
                .andExpect(jsonPath("$.details[0].message").value("Informe a senha atual."));
        mvc.perform(json(put("/users/me/password"), "{\"currentPassword\":\"x\",\"newPassword\":\"caixa20\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("newPassword"))
                .andExpect(jsonPath("$.details[0].message").value("A nova senha precisa ter pelo menos 8 caracteres."));
        mvc.perform(json(put("/users/me/password"), "{\"currentPassword\":\"x\",\"newPassword\":\"abcdefgh\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("newPassword"))
                .andExpect(jsonPath("$.details[0].message").value("A nova senha precisa ter letras e números."));
        mvc.perform(json(put("/users/me/password"), "{\"currentPassword\":\"x\",\"newPassword\":\"" + "a".repeat(72) + "1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("newPassword"))
                .andExpect(jsonPath("$.details[0].message").value(TOO_LONG));
        mvc.perform(json(put("/users/me/password"), "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[*].field").value(containsInAnyOrder("currentPassword", "newPassword")));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("PUT /users/me/password com a senha atual errada: 400 (não 401) com details em currentPassword")
    void changePasswordWrongCurrent() throws Exception {
        doThrow(new InvalidPasswordException("currentPassword", "Senha atual incorreta."))
                .when(service).changePassword(eq(COMMON_ID), any());

        mvc.perform(json(put("/users/me/password"), "{\"currentPassword\":\"errada\",\"newPassword\":\"caixa2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("Dados inválidos"))
                .andExpect(jsonPath("$.details.length()").value(1))
                .andExpect(jsonPath("$.details[0].field").value("currentPassword"))
                .andExpect(jsonPath("$.details[0].message").value("Senha atual incorreta."))
                .andExpect(content().string(not(containsString("errada"))));
    }

    @Test
    @DisplayName("PUT /users/me/password com a nova igual à atual: 400 com details em newPassword")
    void changePasswordSameAsCurrent() throws Exception {
        doThrow(new InvalidPasswordException("newPassword", "A nova senha precisa ser diferente da atual."))
                .when(service).changePassword(eq(COMMON_ID), any());

        mvc.perform(json(put("/users/me/password"), "{\"currentPassword\":\"caixa2026\",\"newPassword\":\"caixa2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("newPassword"))
                .andExpect(jsonPath("$.details[0].message").value("A nova senha precisa ser diferente da atual."));
    }
}
