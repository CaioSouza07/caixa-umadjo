package com.umadjo.api.domain.canteen.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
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

import com.umadjo.api.domain.canteen.dto.DebtorDetailResponse;
import com.umadjo.api.domain.canteen.dto.DebtorItemResponse;
import com.umadjo.api.domain.canteen.dto.DebtorListResponse;
import com.umadjo.api.domain.canteen.dto.DebtorOpenFiadoResponse;
import com.umadjo.api.domain.canteen.dto.DebtorSuggestionResponse;
import com.umadjo.api.domain.canteen.dto.DebtorSummaryResponse;
import com.umadjo.api.domain.canteen.dto.ForgiveAllResponse;
import com.umadjo.api.domain.canteen.dto.ReceiveAllResponse;
import com.umadjo.api.domain.canteen.service.DebtorService;
import com.umadjo.api.domain.canteen.service.FiadoService;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.entity.UserRole;
import com.umadjo.api.domain.user.repository.UserRepository;
import com.umadjo.api.infra.authentication.config.SecurityConfig;
import com.umadjo.api.infra.authentication.config.SecurityErrorHandler;
import com.umadjo.api.infra.authentication.service.TokenService;
import com.umadjo.api.infra.exception.exceptions.DebtorNotFoundException;
import com.umadjo.api.infra.exception.exceptions.NoOpenFiadosException;
import com.umadjo.api.infra.time.TimeConfig;

@WebMvcTest(DebtorController.class)
@Import({ SecurityConfig.class, SecurityErrorHandler.class, TimeConfig.class })
@TestPropertySource(properties = "api.security.cors.origins=http://localhost:5173")
class DebtorControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private DebtorService service;
    @MockitoBean
    private FiadoService fiadoService;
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
    @DisplayName("GET /debtors com status=open ou sem status: 200 com resumo e itens")
    void list() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.listOpen()).thenReturn(new DebtorListResponse(new DebtorSummaryResponse(3800L, 3L),
                List.of(new DebtorItemResponse(id, "Pedro Henrique", 1900L, 2L, 2L))));

        mvc.perform(asCommon(get("/debtors").param("status", "open")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalOpenCents").value(3800))
                .andExpect(jsonPath("$.summary.debtorsCount").value(3))
                .andExpect(jsonPath("$.items[0].id").value(id.toString()))
                .andExpect(jsonPath("$.items[0].name").value("Pedro Henrique"))
                .andExpect(jsonPath("$.items[0].openCents").value(1900))
                .andExpect(jsonPath("$.items[0].openCount").value(2))
                .andExpect(jsonPath("$.items[0].canteenCount").value(2));
        mvc.perform(asCommon(get("/debtors"))).andExpect(status().isOk());
        mvc.perform(asCommon(get("/debtors").param("status", ""))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /debtors com outro status: 400 com details em status")
    void listInvalidStatus() throws Exception {
        for (String status : new String[] { "closed", "OPEN", "paid" }) {
            mvc.perform(asCommon(get("/debtors").param("status", status)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Dados inválidos"))
                    .andExpect(jsonPath("$.details[0].field").value("status"))
                    .andExpect(jsonPath("$.details[0].message").value("Valor inválido."));
        }
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("GET /debtors/suggestions: 200 com a lista; q é opcional")
    void suggestions() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.suggestions("pe")).thenReturn(List.of(new DebtorSuggestionResponse(id, "Pedro Henrique", 1900L)));

        mvc.perform(asCommon(get("/debtors/suggestions").param("q", "pe")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].name").value("Pedro Henrique"))
                .andExpect(jsonPath("$[0].openCents").value(1900));
        mvc.perform(asCommon(get("/debtors/suggestions"))).andExpect(status().isOk());
        verify(service).suggestions(null);
    }

    @Test
    @DisplayName("GET /debtors/{id}: 200 com totais e fiados abertos; inexistente 404")
    void detail() throws Exception {
        UUID id = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        UUID canteenId = UUID.randomUUID();
        when(service.detail(id)).thenReturn(new DebtorDetailResponse(id, "Pedro Henrique", 1400L, 1000L, 500L, List.of(
                new DebtorOpenFiadoResponse(UUID.randomUUID(), canteenId, "Culto de jovens", LocalDate.of(2026, 11, 16), "2 salgados", 1400L))));
        when(service.detail(missing)).thenThrow(new DebtorNotFoundException("Pessoa não encontrada"));

        mvc.perform(asCommon(get("/debtors/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openCents").value(1400))
                .andExpect(jsonPath("$.paidCents").value(1000))
                .andExpect(jsonPath("$.forgivenCents").value(500))
                .andExpect(jsonPath("$.openFiados[0].canteenId").value(canteenId.toString()))
                .andExpect(jsonPath("$.openFiados[0].canteenName").value("Culto de jovens"))
                .andExpect(jsonPath("$.openFiados[0].canteenDate").value("2026-11-16"));
        mvc.perform(asCommon(get("/debtors/" + missing)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Pessoa não encontrada"));
    }

    @Test
    @DisplayName("receber tudo e perdoar tudo: 200; sem fiado aberto 409; pessoa inexistente 404")
    void resolveAll() throws Exception {
        UUID id = UUID.randomUUID();
        UUID empty = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        when(fiadoService.receiveAll(id)).thenReturn(new ReceiveAllResponse(transactionId, 1900L, 2));
        when(fiadoService.forgiveAll(id)).thenReturn(new ForgiveAllResponse(1900L, 2));
        when(fiadoService.receiveAll(empty)).thenThrow(new NoOpenFiadosException("Nenhum fiado em aberto para esta pessoa."));
        when(fiadoService.forgiveAll(missing)).thenThrow(new DebtorNotFoundException("Pessoa não encontrada"));

        mvc.perform(asCommon(post("/debtors/" + id + "/receive-all")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value(transactionId.toString()))
                .andExpect(jsonPath("$.amountCents").value(1900))
                .andExpect(jsonPath("$.count").value(2));
        mvc.perform(asCommon(post("/debtors/" + id + "/forgive-all")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountCents").value(1900))
                .andExpect(jsonPath("$.count").value(2))
                .andExpect(jsonPath("$.transactionId").doesNotExist());
        mvc.perform(asCommon(post("/debtors/" + empty + "/receive-all")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("Nenhum fiado em aberto para esta pessoa."));
        mvc.perform(asCommon(post("/debtors/" + missing + "/forgive-all")))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("sem token: 401 em todas as rotas de pessoas")
    void withoutToken() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/debtors")).andExpect(status().isUnauthorized());
        mvc.perform(get("/debtors/suggestions")).andExpect(status().isUnauthorized());
        mvc.perform(get("/debtors/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(post("/debtors/" + id + "/receive-all")).andExpect(status().isUnauthorized());
        mvc.perform(post("/debtors/" + id + "/forgive-all")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service, fiadoService);
    }
}
