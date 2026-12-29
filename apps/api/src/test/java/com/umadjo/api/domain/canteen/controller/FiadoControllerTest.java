package com.umadjo.api.domain.canteen.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.umadjo.api.domain.canteen.dto.ForgiveResponse;
import com.umadjo.api.domain.canteen.dto.ReceiveResponse;
import com.umadjo.api.domain.canteen.service.FiadoService;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.entity.UserRole;
import com.umadjo.api.domain.user.repository.UserRepository;
import com.umadjo.api.infra.authentication.config.SecurityConfig;
import com.umadjo.api.infra.authentication.config.SecurityErrorHandler;
import com.umadjo.api.infra.authentication.service.TokenService;
import com.umadjo.api.infra.exception.exceptions.FiadoAlreadyResolvedException;
import com.umadjo.api.infra.exception.exceptions.FiadoNotFoundException;
import com.umadjo.api.infra.time.TimeConfig;

@WebMvcTest(FiadoController.class)
@Import({ SecurityConfig.class, SecurityErrorHandler.class, TimeConfig.class })
@TestPropertySource(properties = "api.security.cors.origins=http://localhost:5173")
class FiadoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private FiadoService service;
    @MockitoBean
    private TokenService tokenService;
    @MockitoBean
    private UserRepository userRepository;

    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-11-20T15:00:00Z"), TimeConfig.ZONE);
    }

    private static MockHttpServletRequestBuilder asCommon(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer token-comum");
    }

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("comum@teste.com");
        user.setRole(UserRole.COMMON);
        user.setActive(true);
        when(tokenService.validateToken("token-comum")).thenReturn("comum@teste.com");
        when(userRepository.findByEmail("comum@teste.com")).thenReturn(Optional.of(user));
    }

    @Test
    @DisplayName("POST /fiados/{id}/receive: 200 com transactionId e amountCents")
    void receive() throws Exception {
        UUID id = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        when(service.receive(id)).thenReturn(new ReceiveResponse(transactionId, 1000L));

        mvc.perform(asCommon(post("/fiados/" + id + "/receive")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value(transactionId.toString()))
                .andExpect(jsonPath("$.amountCents").value(1000));
    }

    @Test
    @DisplayName("POST /fiados/{id}/forgive: 200 só com amountCents")
    void forgive() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.forgive(id)).thenReturn(new ForgiveResponse(1000L));

        mvc.perform(asCommon(post("/fiados/" + id + "/forgive")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountCents").value(1000))
                .andExpect(jsonPath("$.transactionId").doesNotExist());
    }

    @Test
    @DisplayName("fiado já resolvido: 409 'Este fiado já foi resolvido.'; inexistente: 404; id inválido: 400")
    void errors() throws Exception {
        UUID resolved = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        when(service.receive(resolved)).thenThrow(new FiadoAlreadyResolvedException("Este fiado já foi resolvido."));
        when(service.forgive(missing)).thenThrow(new FiadoNotFoundException("Fiado não encontrado"));

        mvc.perform(asCommon(post("/fiados/" + resolved + "/receive")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("Este fiado já foi resolvido."))
                .andExpect(jsonPath("$.details").isEmpty());
        mvc.perform(asCommon(post("/fiados/" + missing + "/forgive")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Fiado não encontrado"));
        mvc.perform(asCommon(post("/fiados/abc/receive")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("id"))
                .andExpect(jsonPath("$.details[0].message").value("Valor inválido."));
    }

    @Test
    @DisplayName("sem token: 401")
    void withoutToken() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(post("/fiados/" + id + "/receive")).andExpect(status().isUnauthorized());
        mvc.perform(post("/fiados/" + id + "/forgive")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
