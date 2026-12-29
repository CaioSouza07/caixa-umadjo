package com.umadjo.api.domain.canteen.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.umadjo.api.domain.canteen.dto.CanteenDetailResponse;
import com.umadjo.api.domain.canteen.dto.CanteenFiadoResponse;
import com.umadjo.api.domain.canteen.dto.CanteenItemResponse;
import com.umadjo.api.domain.canteen.dto.CanteenListResponse;
import com.umadjo.api.domain.canteen.dto.CanteenRequest;
import com.umadjo.api.domain.canteen.dto.CanteenSummaryResponse;
import com.umadjo.api.domain.canteen.dto.FiadoRequest;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;
import com.umadjo.api.domain.canteen.service.CanteenService;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.entity.UserRole;
import com.umadjo.api.domain.user.repository.UserRepository;
import com.umadjo.api.infra.authentication.config.SecurityConfig;
import com.umadjo.api.infra.authentication.config.SecurityErrorHandler;
import com.umadjo.api.infra.authentication.service.TokenService;
import com.umadjo.api.infra.exception.exceptions.CanteenNotFoundException;
import com.umadjo.api.infra.time.TimeConfig;

@WebMvcTest(CanteenController.class)
@Import({ SecurityConfig.class, SecurityErrorHandler.class, TimeConfig.class })
@TestPropertySource(properties = "api.security.cors.origins=http://localhost:5173")
class CanteenControllerTest {

    private static final LocalDate DATE = LocalDate.of(2026, 11, 16);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CanteenService service;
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

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return asCommon(request).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static CanteenDetailResponse detail(UUID id) {
        UUID debtorId = UUID.randomUUID();
        return new CanteenDetailResponse(id, "Culto de jovens", DATE, 24500L, 1400L, 25900L, 1L, 0L, List.of(
                new CanteenFiadoResponse(UUID.randomUUID(), debtorId, "Pedro Henrique", "2 salgados", 1400L, FiadoStatus.OPEN, null)));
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
    @DisplayName("POST /canteens como COMMON: 201 com a cantina, e o request chega normalizado")
    void create() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.create(any())).thenReturn(detail(id));

        mvc.perform(json(post("/canteens"), """
                        {"name":"  Culto  de jovens ","date":"2026-11-16","receivedCents":24500,
                         "fiados":[{"debtorName":"Pedro  Henrique","description":"2 salgados","amountCents":1400},
                                   {"debtorName":"Júlia Ramos","amountCents":1000}]}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.date").value("2026-11-16"))
                .andExpect(jsonPath("$.receivedCents").value(24500))
                .andExpect(jsonPath("$.openFiadosCents").value(1400))
                .andExpect(jsonPath("$.totalCents").value(25900))
                .andExpect(jsonPath("$.openCount").value(1))
                .andExpect(jsonPath("$.resolvedCount").value(0))
                .andExpect(jsonPath("$.fiados[0].debtorName").value("Pedro Henrique"))
                .andExpect(jsonPath("$.fiados[0].status").value("OPEN"))
                .andExpect(jsonPath("$.fiados[0].resolvedAt").doesNotExist());

        verify(service).create(new CanteenRequest("Culto de jovens", DATE, 24500L, List.of(
                new FiadoRequest("Pedro Henrique", "2 salgados", 1400L),
                new FiadoRequest("Júlia Ramos", "Itens da cantina", 1000L))));
    }

    @Test
    @DisplayName("POST /canteens com {}: 400 com details de nome, data e recebido ou fiado")
    void createEmptyBody() throws Exception {
        mvc.perform(json(post("/canteens"), "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("Dados inválidos"))
                .andExpect(jsonPath("$.details[*].field").value(containsInAnyOrder("name", "date", "receivedOrFiados")))
                .andExpect(jsonPath("$.details[*].message").value(containsInAnyOrder(
                        "Informe o nome do evento.",
                        "Informe a data da cantina.",
                        "Informe o valor recebido ou adicione pelo menos um fiado.")));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("POST /canteens com data futura (SP), recebido negativo e fiados inválidos: 400 com o caminho de cada fiado")
    void createInvalidValues() throws Exception {
        mvc.perform(json(post("/canteens"), """
                        {"name":"Culto","date":"2026-11-21","receivedCents":-1,
                         "fiados":[{"debtorName":" ","amountCents":0},{"debtorName":"Ana","amountCents":1000000000}]}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.length()").value(5))
                .andExpect(jsonPath("$.details[?(@.field == 'date')].message").value("A data não pode ser no futuro."))
                .andExpect(jsonPath("$.details[?(@.field == 'receivedCents')].message").value("O valor recebido não pode ser negativo."))
                .andExpect(jsonPath("$.details[?(@.field == 'fiados[0].debtorName')].message").value("Informe o nome de quem pegou fiado."))
                .andExpect(jsonPath("$.details[?(@.field == 'fiados[0].amountCents')].message").value("Informe o valor do fiado."))
                .andExpect(jsonPath("$.details[?(@.field == 'fiados[1].amountCents')].message").value("O valor máximo é R$ 9.999.999,99."));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("POST /canteens com recebido fracionado: 400 Corpo da requisição inválido")
    void createFractional() throws Exception {
        mvc.perform(json(post("/canteens"), """
                        {"name":"Culto","date":"2026-11-16","receivedCents":10.5}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Corpo da requisição inválido"));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("GET /canteens: 200 com ano, resumo e itens; o ano é opcional")
    void list() throws Exception {
        UUID id = UUID.randomUUID();
        CanteenListResponse response = new CanteenListResponse(2026, new CanteenSummaryResponse(24500L, 1400L, 25900L),
                List.of(new CanteenItemResponse(id, "Culto de jovens", DATE, 24500L, 1400L, 25900L, 1L, 0L)));
        when(service.list(2026)).thenReturn(response);
        when(service.list(null)).thenReturn(response);

        mvc.perform(asCommon(get("/canteens").param("year", "2026")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2026))
                .andExpect(jsonPath("$.summary.receivedCents").value(24500))
                .andExpect(jsonPath("$.summary.openFiadosCents").value(1400))
                .andExpect(jsonPath("$.summary.totalCents").value(25900))
                .andExpect(jsonPath("$.items[0].id").value(id.toString()))
                .andExpect(jsonPath("$.items[0].openCount").value(1))
                .andExpect(jsonPath("$.items[0].resolvedCount").value(0));
        mvc.perform(asCommon(get("/canteens"))).andExpect(status().isOk());
        verify(service).list(null);
    }

    @Test
    @DisplayName("GET /canteens com ano inválido: 400 com details em year")
    void listInvalidYear() throws Exception {
        mvc.perform(asCommon(get("/canteens").param("year", "abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("year"))
                .andExpect(jsonPath("$.details[0].message").value("Valor inválido."));
        mvc.perform(asCommon(get("/canteens").param("year", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].message").value("Ano inválido."));
        mvc.perform(asCommon(get("/canteens").param("year", "10000")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].message").value("Ano inválido."));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("GET /canteens/{id}: 200; inexistente 404; id que não é UUID 400")
    void detailById() throws Exception {
        UUID id = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        when(service.detail(id)).thenReturn(detail(id));
        when(service.detail(missing)).thenThrow(new CanteenNotFoundException("Cantina não encontrada"));

        mvc.perform(asCommon(get("/canteens/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fiados[0].amountCents").value(1400));
        mvc.perform(asCommon(get("/canteens/" + missing)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("Cantina não encontrada"));
        mvc.perform(asCommon(get("/canteens/abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("id"));
    }

    @Test
    @DisplayName("POST /canteens/{id}/fiados: 201 com o fiado; corpo inválido 400; cantina inexistente 404")
    void addFiado() throws Exception {
        UUID id = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        UUID fiadoId = UUID.randomUUID();
        UUID debtorId = UUID.randomUUID();
        when(service.addFiado(eq(id), any())).thenReturn(
                new CanteenFiadoResponse(fiadoId, debtorId, "Pedro Henrique", "Itens da cantina", 500L, FiadoStatus.OPEN, null));
        when(service.addFiado(eq(missing), any())).thenThrow(new CanteenNotFoundException("Cantina não encontrada"));

        mvc.perform(json(post("/canteens/" + id + "/fiados"), """
                        {"debtorName":"pedro  henrique","amountCents":500}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(fiadoId.toString()))
                .andExpect(jsonPath("$.debtorId").value(debtorId.toString()))
                .andExpect(jsonPath("$.debtorName").value("Pedro Henrique"));
        verify(service).addFiado(id, new FiadoRequest("pedro henrique", "Itens da cantina", 500L));

        mvc.perform(json(post("/canteens/" + id + "/fiados"), "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[*].field").value(containsInAnyOrder("debtorName", "amountCents")))
                .andExpect(jsonPath("$.details[*].message").value(containsInAnyOrder(
                        "Informe o nome de quem pegou fiado.", "Informe o valor do fiado.")));
        mvc.perform(json(post("/canteens/" + missing + "/fiados"), """
                        {"debtorName":"Pedro","amountCents":500}
                        """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Cantina não encontrada"));
    }

    @Test
    @DisplayName("sem token: 401 em todas as rotas de cantinas")
    void withoutToken() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(post("/canteens").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
        mvc.perform(get("/canteens")).andExpect(status().isUnauthorized());
        mvc.perform(get("/canteens/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(post("/canteens/" + id + "/fiados").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
