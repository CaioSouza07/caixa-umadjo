package com.umadjo.api.domain.transaction.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.umadjo.api.domain.transaction.dto.TransactionPageResponse;
import com.umadjo.api.domain.transaction.dto.TransactionRequest;
import com.umadjo.api.domain.transaction.dto.TransactionResponse;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.MonthSummary;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.PeriodSummary;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.WeekSummary;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.service.TransactionService;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.entity.UserRole;
import com.umadjo.api.domain.user.repository.UserRepository;
import com.umadjo.api.infra.authentication.config.SecurityConfig;
import com.umadjo.api.infra.authentication.config.SecurityErrorHandler;
import com.umadjo.api.infra.authentication.service.TokenService;
import com.umadjo.api.infra.exception.exceptions.InvalidPeriodException;
import com.umadjo.api.infra.exception.exceptions.TransactionNotEditableException;
import com.umadjo.api.infra.exception.exceptions.TransactionNotFoundException;
import com.umadjo.api.infra.time.TimeConfig;

@WebMvcTest(TransactionController.class)
@Import({ SecurityConfig.class, SecurityErrorHandler.class, TimeConfig.class })
@TestPropertySource(properties = "api.security.cors.origins=http://localhost:5173")
class TransactionControllerTest {

    private static final String VALID_BODY = """
            {"date":"2026-11-15","description":"  Oferta  do culto de jovens ","type":"IN","amountCents":35000}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TransactionService service;
    @MockitoBean
    private TokenService tokenService;
    @MockitoBean
    private UserRepository userRepository;

    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-11-20T15:00:00Z"), TimeConfig.ZONE);
    }

    private static User user(String email, UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(email);
        user.setRole(role);
        user.setActive(true);
        return user;
    }

    private static TransactionResponse response(UUID id) {
        Instant created = Instant.parse("2026-11-15T13:00:00Z");
        return new TransactionResponse(id, LocalDate.of(2026, 11, 15), "Oferta do culto de jovens", TransactionType.IN,
                TransactionOrigin.MANUAL, 35000L, created, created);
    }

    private static MockHttpServletRequestBuilder asCommon(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer token-comum");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return asCommon(request).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @BeforeEach
    void setUp() {
        when(tokenService.validateToken("token-comum")).thenReturn("comum@teste.com");
        when(userRepository.findByEmail("comum@teste.com")).thenReturn(Optional.of(user("comum@teste.com", UserRole.COMMON)));
    }

    @Test
    @DisplayName("POST como COMMON: 201 com o lançamento e descrição já normalizada no request")
    void create() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.create(any())).thenReturn(response(id));

        mvc.perform(json(post("/transactions"), VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.date").value("2026-11-15"))
                .andExpect(jsonPath("$.type").value("IN"))
                .andExpect(jsonPath("$.origin").value("MANUAL"))
                .andExpect(jsonPath("$.amountCents").value(35000))
                .andExpect(jsonPath("$.createdAt").value("2026-11-15T13:00:00Z"));

        verify(service).create(new TransactionRequest(LocalDate.of(2026, 11, 15), "Oferta do culto de jovens", "IN", 35000L));
    }

    @Test
    @DisplayName("POST com {}: 400 com details de date, description, type e amountCents")
    void createEmptyBody() throws Exception {
        mvc.perform(json(post("/transactions"), "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("Dados inválidos"))
                .andExpect(jsonPath("$.details[*].field").value(containsInAnyOrder("date", "description", "type", "amountCents")))
                .andExpect(jsonPath("$.details[*].message").value(containsInAnyOrder(
                        "Informe a data do lançamento.",
                        "Informe a descrição do lançamento.",
                        "Tipo deve ser IN ou OUT.",
                        "Informe um valor maior que zero.")));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("POST com data futura (no fuso de São Paulo), tipo CANTINA e valor acima do máximo: 400")
    void createInvalidValues() throws Exception {
        mvc.perform(json(post("/transactions"), """
                        {"date":"2026-11-21","description":"x","type":"CANTINA","amountCents":1000000000}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.length()").value(3))
                .andExpect(jsonPath("$.details[?(@.field == 'date')].message").value("A data não pode ser no futuro."))
                .andExpect(jsonPath("$.details[?(@.field == 'type')].message").value("Tipo deve ser IN ou OUT."))
                .andExpect(jsonPath("$.details[?(@.field == 'amountCents')].message").value("O valor máximo é R$ 9.999.999,99."));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("POST com amountCents fracionado: 400 em vez de truncar o valor")
    void createFractionalAmount() throws Exception {
        mvc.perform(json(post("/transactions"), """
                        {"date":"2026-11-15","description":"x","type":"IN","amountCents":10.5}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Corpo da requisição inválido"));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("sem token: 401 em todas as rotas de lançamentos")
    void withoutToken() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
        mvc.perform(get("/transactions")).andExpect(status().isUnauthorized());
        mvc.perform(get("/transactions/summary").param("from", "2026-11").param("to", "2026-11")).andExpect(status().isUnauthorized());
        mvc.perform(get("/transactions/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(put("/transactions/" + id).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/transactions/" + id)).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("GET por id: 200 ou 404 com a mensagem do lançamento")
    void findById() throws Exception {
        UUID id = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        when(service.findById(id)).thenReturn(response(id));
        when(service.findById(missing)).thenThrow(new TransactionNotFoundException("Lançamento não encontrado"));

        mvc.perform(asCommon(get("/transactions/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
        mvc.perform(asCommon(get("/transactions/" + missing)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("Lançamento não encontrado"))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    @DisplayName("id que não é UUID: 400 com details no parâmetro")
    void invalidId() throws Exception {
        mvc.perform(asCommon(get("/transactions/abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dados inválidos"))
                .andExpect(jsonPath("$.details[0].field").value("id"))
                .andExpect(jsonPath("$.details[0].message").value("Valor inválido."));
    }

    @Test
    @DisplayName("PUT: 200, 404 e 409 para lançamento da Cantina")
    void update() throws Exception {
        UUID id = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        UUID cantina = UUID.randomUUID();
        when(service.update(eq(id), any())).thenReturn(response(id));
        when(service.update(eq(missing), any())).thenThrow(new TransactionNotFoundException("Lançamento não encontrado"));
        when(service.update(eq(cantina), any())).thenThrow(
                new TransactionNotEditableException("Este lançamento foi gerado pela Cantina. Altere pela tela Cantina."));

        mvc.perform(json(put("/transactions/" + id), VALID_BODY)).andExpect(status().isOk());
        mvc.perform(json(put("/transactions/" + missing), VALID_BODY)).andExpect(status().isNotFound());
        mvc.perform(json(put("/transactions/" + cantina), VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("Este lançamento foi gerado pela Cantina. Altere pela tela Cantina."));
    }

    @Test
    @DisplayName("PUT com corpo inválido: 400 sem chamar o service")
    void updateInvalid() throws Exception {
        mvc.perform(json(put("/transactions/" + UUID.randomUUID()), "{\"description\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.length()").value(4));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("DELETE: 204 sem corpo, 404 e 409")
    void deleteTransaction() throws Exception {
        UUID id = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        UUID fiado = UUID.randomUUID();
        doThrow(new TransactionNotFoundException("Lançamento não encontrado")).when(service).delete(missing);
        doThrow(new TransactionNotEditableException("Este lançamento foi gerado pela Cantina. Altere pela tela Cantina."))
                .when(service).delete(fiado);

        mvc.perform(asCommon(delete("/transactions/" + id)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(service).delete(id);
        mvc.perform(asCommon(delete("/transactions/" + missing))).andExpect(status().isNotFound());
        mvc.perform(asCommon(delete("/transactions/" + fiado))).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("GET lista: repassa filtros e usa page 0 e size 50 por padrão")
    void list() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.list(any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new TransactionPageResponse(List.of(response(id)), 0, 50, 1, 1));

        mvc.perform(asCommon(get("/transactions")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(id.toString()))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
        verify(service).list(null, null, null, null, 0, 50);

        mvc.perform(asCommon(get("/transactions").param("from", "2026-10").param("to", "2026-11")
                        .param("type", "CANTINA").param("q", "350,00").param("page", "2").param("size", "200")))
                .andExpect(status().isOk());
        verify(service).list("2026-10", "2026-11", TransactionType.CANTINA, "350,00", 2, 200);
    }

    @Test
    @DisplayName("GET lista com type, page ou size inválidos: 400 com details")
    void listInvalidParams() throws Exception {
        mvc.perform(asCommon(get("/transactions").param("type", "FOO")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dados inválidos"))
                .andExpect(jsonPath("$.details[0].field").value("type"))
                .andExpect(jsonPath("$.details[0].message").value("Valor inválido."));
        mvc.perform(asCommon(get("/transactions").param("page", "abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("page"));
        mvc.perform(asCommon(get("/transactions").param("size", "201")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dados inválidos"))
                .andExpect(jsonPath("$.details[0].field").value("size"))
                .andExpect(jsonPath("$.details[0].message").value("O tamanho da página deve ficar entre 1 e 200."));
        mvc.perform(asCommon(get("/transactions").param("size", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("size"));
        mvc.perform(asCommon(get("/transactions").param("page", "-1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("page"))
                .andExpect(jsonPath("$.details[0].message").value("A página deve ser maior ou igual a 0."));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("período inválido: 400 com a mensagem do período e details vazio")
    void invalidPeriod() throws Exception {
        when(service.list(eq("2026-11"), isNull(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new InvalidPeriodException("Período inválido. Use o formato AAAA-MM."));
        when(service.summary(anyString(), anyString()))
                .thenThrow(new InvalidPeriodException("O período não pode passar do mês atual."));

        mvc.perform(asCommon(get("/transactions").param("from", "2026-11")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Período inválido. Use o formato AAAA-MM."))
                .andExpect(jsonPath("$.details").isEmpty());
        mvc.perform(asCommon(get("/transactions/summary").param("from", "2026-11").param("to", "2026-12")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("O período não pode passar do mês atual."));
    }

    @Test
    @DisplayName("GET summary: 200 com período, meses e semanas; from e to ausentes chegam como null")
    void summary() throws Exception {
        when(service.summary("2026-11", "2026-11")).thenReturn(new TransactionSummaryResponse("2026-11", "2026-11", 120000,
                new PeriodSummary(0, 35000, 5000, 0, 30000, 2),
                List.of(new MonthSummary("2026-11", 35000, 5000, 30000, 30000)),
                List.of(new WeekSummary(1, 1, 7, 35000, 0), new WeekSummary(2, 8, 14, 0, 5000),
                        new WeekSummary(3, 15, 21, 0, 0), new WeekSummary(4, 22, 30, 0, 0))));

        mvc.perform(asCommon(get("/transactions/summary").param("from", "2026-11").param("to", "2026-11")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-11"))
                .andExpect(jsonPath("$.currentBalanceCents").value(120000))
                .andExpect(jsonPath("$.period.closingBalanceCents").value(30000))
                .andExpect(jsonPath("$.months[0].month").value("2026-11"))
                .andExpect(jsonPath("$.weeks.length()").value(4))
                .andExpect(jsonPath("$.weeks[3].endDay").value(30));

        when(service.summary(null, null)).thenThrow(new InvalidPeriodException("Período inválido. Use o formato AAAA-MM."));
        mvc.perform(asCommon(get("/transactions/summary")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Período inválido. Use o formato AAAA-MM."));
        verify(service, never()).findById(any());
    }
}
