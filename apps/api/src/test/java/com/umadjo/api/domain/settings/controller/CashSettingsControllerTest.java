package com.umadjo.api.domain.settings.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.umadjo.api.domain.settings.dto.CashSettingsResponse;
import com.umadjo.api.domain.settings.dto.UpdateCashSettingsRequest;
import com.umadjo.api.domain.settings.service.CashSettingsService;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.entity.UserRole;
import com.umadjo.api.domain.user.repository.UserRepository;
import com.umadjo.api.infra.authentication.config.SecurityConfig;
import com.umadjo.api.infra.authentication.config.SecurityErrorHandler;
import com.umadjo.api.infra.authentication.service.TokenService;

@WebMvcTest(CashSettingsController.class)
@Import({ SecurityConfig.class, SecurityErrorHandler.class })
@TestPropertySource(properties = "api.security.cors.origins=http://localhost:5173")
class CashSettingsControllerTest {

    private static final Instant UPDATED = Instant.parse("2026-11-20T15:00:00Z");
    private static final String RANGE_MESSAGE = "O saldo de abertura deve ficar entre -R$ 9.999.999,99 e R$ 9.999.999,99.";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CashSettingsService service;
    @MockitoBean
    private TokenService tokenService;
    @MockitoBean
    private UserRepository userRepository;

    private static User user(String email, UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(email);
        user.setRole(role);
        user.setActive(true);
        return user;
    }

    @BeforeEach
    void setUp() {
        when(tokenService.validateToken("token-admin")).thenReturn("admin@teste.com");
        when(tokenService.validateToken("token-comum")).thenReturn("comum@teste.com");
        when(userRepository.findByEmail("admin@teste.com")).thenReturn(Optional.of(user("admin@teste.com", UserRole.ADMIN)));
        when(userRepository.findByEmail("comum@teste.com")).thenReturn(Optional.of(user("comum@teste.com", UserRole.COMMON)));
    }

    @Test
    @DisplayName("GET como COMMON: 200 com o saldo de abertura")
    void getAsCommon() throws Exception {
        when(service.get()).thenReturn(new CashSettingsResponse(35000, UPDATED));

        mvc.perform(get("/settings/cash").header("Authorization", "Bearer token-comum"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openingBalanceCents").value(35000))
                .andExpect(jsonPath("$.updatedAt").value("2026-11-20T15:00:00Z"));
    }

    @Test
    @DisplayName("sem token: 401 no GET e no PUT")
    void withoutToken() throws Exception {
        mvc.perform(get("/settings/cash")).andExpect(status().isUnauthorized());
        mvc.perform(put("/settings/cash").contentType(MediaType.APPLICATION_JSON).content("{\"openingBalanceCents\":1}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("PUT como COMMON: 403 e o service nem é chamado")
    void putAsCommon() throws Exception {
        mvc.perform(put("/settings/cash").header("Authorization", "Bearer token-comum")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"openingBalanceCents\":35000}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("Você não tem permissão para realizar esta ação"));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("PUT como ADMIN: 200, aceitando saldo negativo")
    void putAsAdmin() throws Exception {
        when(service.update(any())).thenReturn(new CashSettingsResponse(-35000, UPDATED));

        mvc.perform(put("/settings/cash").header("Authorization", "Bearer token-admin")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"openingBalanceCents\":-35000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openingBalanceCents").value(-35000));
        verify(service).update(new UpdateCashSettingsRequest(-35000L));
    }

    @Test
    @DisplayName("PUT como ADMIN com valor ausente ou fora do limite: 400 com details")
    void putInvalid() throws Exception {
        mvc.perform(put("/settings/cash").header("Authorization", "Bearer token-admin")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("openingBalanceCents"))
                .andExpect(jsonPath("$.details[0].message").value("Informe o saldo de abertura."));
        for (String value : new String[] { "1000000000", "-1000000000" }) {
            mvc.perform(put("/settings/cash").header("Authorization", "Bearer token-admin")
                            .contentType(MediaType.APPLICATION_JSON).content("{\"openingBalanceCents\":" + value + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.details[0].message").value(RANGE_MESSAGE));
        }
        verifyNoInteractions(service);
    }
}
