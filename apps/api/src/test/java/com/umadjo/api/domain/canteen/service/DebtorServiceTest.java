package com.umadjo.api.domain.canteen.service;

import static com.umadjo.api.domain.canteen.service.CanteenFixtures.canteen;
import static com.umadjo.api.domain.canteen.service.CanteenFixtures.debtor;
import static com.umadjo.api.domain.canteen.service.CanteenFixtures.fiado;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.umadjo.api.domain.canteen.dto.DebtorDetailResponse;
import com.umadjo.api.domain.canteen.dto.DebtorItemResponse;
import com.umadjo.api.domain.canteen.dto.DebtorListResponse;
import com.umadjo.api.domain.canteen.dto.DebtorOpenFiadoResponse;
import com.umadjo.api.domain.canteen.dto.DebtorSuggestionResponse;
import com.umadjo.api.domain.canteen.dto.DebtorSummaryResponse;
import com.umadjo.api.domain.canteen.entity.Canteen;
import com.umadjo.api.domain.canteen.entity.Debtor;
import com.umadjo.api.domain.canteen.entity.Fiado;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;
import com.umadjo.api.domain.canteen.mapper.CanteenMapper;
import com.umadjo.api.domain.canteen.repository.DebtorOpenTotals;
import com.umadjo.api.domain.canteen.repository.DebtorRepository;
import com.umadjo.api.domain.canteen.repository.DebtorSuggestion;
import com.umadjo.api.domain.canteen.repository.FiadoRepository;
import com.umadjo.api.domain.canteen.repository.OpenFiadosTotals;
import com.umadjo.api.domain.canteen.repository.StatusTotal;
import com.umadjo.api.infra.exception.exceptions.DebtorNotFoundException;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class DebtorServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T15:00:00.123456789Z");
    private static final Clock CLOCK = Clock.fixed(NOW, TimeConfig.ZONE);

    record OpenTotals(UUID getId, String getName, long getOpenCents, long getOpenCount, long getCanteenCount)
            implements DebtorOpenTotals {}

    record Suggestion(UUID getId, String getName, long getOpenCents) implements DebtorSuggestion {}

    record Totals(long getTotalOpenCents, long getDebtorsCount) implements OpenFiadosTotals {}

    record ByStatus(FiadoStatus getStatus, long getAmountCents) implements StatusTotal {}

    @Mock
    private DebtorRepository repository;
    @Mock
    private FiadoRepository fiadoRepository;

    private DebtorService service;

    @BeforeEach
    void setUp() {
        service = new DebtorService(repository, fiadoRepository, new CanteenMapper(), CLOCK);
    }

    @Test
    @DisplayName("resolve: nome já cadastrado (com acento ou caixa diferente) reaproveita a pessoa, sem inserir")
    void resolveExisting() {
        Debtor julia = debtor("Júlia Ramos");
        when(repository.findByNameKey("julia ramos")).thenReturn(Optional.of(julia));

        Map<String, Debtor> debtors = service.resolve(List.of("julia  RAMOS"));

        assertThat(debtors).containsExactlyEntriesOf(Map.of("julia ramos", julia));
        verify(repository, never()).insertIfAbsent(any(), any(), any(), any());
    }

    @Test
    @DisplayName("resolve: nome novo é inserido com o nome normalizado, a chave e o horário do Clock")
    void resolveNew() {
        Debtor created = debtor("Pedro Henrique");
        when(repository.findByNameKey("pedro henrique")).thenReturn(Optional.empty(), Optional.of(created));
        when(repository.insertIfAbsent(any(), anyString(), anyString(), any())).thenReturn(1);

        Map<String, Debtor> debtors = service.resolve(List.of("  Pedro   Henrique "));

        verify(repository).insertIfAbsent(any(UUID.class), eq("Pedro Henrique"), eq("pedro henrique"),
                eq(Instant.parse("2026-11-20T15:00:00.123456Z")));
        assertThat(debtors.get("pedro henrique")).isSameAs(created);
    }

    @Test
    @DisplayName("resolve: outro pedido criou a mesma pessoa no meio (insert ignorado pelo ON CONFLICT) e ela é lida, sem erro")
    void resolveConcurrentInsert() {
        Debtor createdByOther = debtor("Zélia Nova");
        when(repository.findByNameKey("zelia nova")).thenReturn(Optional.empty(), Optional.of(createdByOther));
        when(repository.insertIfAbsent(any(), anyString(), anyString(), any())).thenReturn(0);

        assertThat(service.resolve(List.of("ZELIA NOVA")).get("zelia nova")).isSameAs(createdByOther);
    }

    @Test
    @DisplayName("resolve: o mesmo nome repetido no pedido vira uma pessoa só, com o primeiro nome digitado")
    void resolveRepeatedNames() {
        Debtor iris = debtor("Íris Souza");
        when(repository.findByNameKey("iris souza")).thenReturn(Optional.empty(), Optional.of(iris));
        when(repository.insertIfAbsent(any(), anyString(), anyString(), any())).thenReturn(1);

        Map<String, Debtor> debtors = service.resolve(List.of("Íris Souza", "iris  souza", "ÍRIS SOUZA"));

        assertThat(debtors).hasSize(1);
        verify(repository, times(1)).insertIfAbsent(any(), eq("Íris Souza"), eq("iris souza"), any());
    }

    @Test
    @DisplayName("resolve: pessoas resolvidas em ordem de chave, para pedidos simultâneos não travarem em ordem inversa")
    void resolveInKeyOrder() {
        when(repository.findByNameKey(anyString())).thenAnswer(invocation -> Optional.of(debtor(invocation.getArgument(0))));

        service.resolve(List.of("Zeca", "ana", "Bruno"));

        InOrder order = inOrder(repository);
        order.verify(repository).findByNameKey("ana");
        order.verify(repository).findByNameKey("bruno");
        order.verify(repository).findByNameKey("zeca");
    }

    @Test
    @DisplayName("listOpen: resumo e itens vêm das somas do banco, sem paginar")
    void listOpen() {
        UUID pedro = UUID.randomUUID();
        when(fiadoRepository.sumOpen(FiadoStatus.OPEN)).thenReturn(new Totals(3800L, 3L));
        when(repository.findOpenTotals(FiadoStatus.OPEN, Pageable.unpaged()))
                .thenReturn(List.of(new OpenTotals(pedro, "Pedro Henrique", 1900L, 2L, 2L)));

        DebtorListResponse response = service.listOpen();

        assertThat(response.summary()).isEqualTo(new DebtorSummaryResponse(3800L, 3L));
        assertThat(response.items()).containsExactly(new DebtorItemResponse(pedro, "Pedro Henrique", 1900L, 2L, 2L));
    }

    @Test
    @DisplayName("sugestões com q: busca a chave normalizada com contains, % e _ escapados, limite de 5")
    void suggestions() {
        UUID id = UUID.randomUUID();
        when(repository.findSuggestions(anyString(), eq(FiadoStatus.OPEN), any()))
                .thenReturn(List.of(new Suggestion(id, "Pedro Henrique", 1900L)));

        List<DebtorSuggestionResponse> response = service.suggestions("  PÊ_100% ");

        ArgumentCaptor<String> pattern = ArgumentCaptor.forClass(String.class);
        verify(repository).findSuggestions(pattern.capture(), eq(FiadoStatus.OPEN), eq(PageRequest.of(0, 5)));
        assertThat(pattern.getValue()).isEqualTo("%pe!_100!%%");
        assertThat(response).containsExactly(new DebtorSuggestionResponse(id, "Pedro Henrique", 1900L));
        verify(repository, never()).findOpenTotals(any(), any());
    }

    @Test
    @DisplayName("sugestões sem q (ausente, vazio ou só espaços): os 5 que mais devem")
    void suggestionsWithoutQuery() {
        UUID id = UUID.randomUUID();
        when(repository.findOpenTotals(FiadoStatus.OPEN, PageRequest.of(0, 5)))
                .thenReturn(List.of(new OpenTotals(id, "Pedro Henrique", 1900L, 2L, 2L)));

        for (String q : new String[] { null, "", "   " }) {
            assertThat(service.suggestions(q)).containsExactly(new DebtorSuggestionResponse(id, "Pedro Henrique", 1900L));
        }
        verify(repository, never()).findSuggestions(any(), any(), any());
    }

    @Test
    @DisplayName("escapeLike: escapa o caractere de escape, % e _")
    void escapeLike() {
        assertThat(DebtorService.escapeLike("a!b%c_d")).isEqualTo("a!!b!%c!_d");
    }

    @Test
    @DisplayName("detail: totais por status (zero quando não há) e fiados abertos com a cantina")
    void detail() {
        Debtor pedro = debtor("Pedro Henrique");
        Canteen culto = canteen("Culto de jovens", LocalDate.of(2026, 11, 16), 0L);
        Fiado open = fiado(culto, pedro, 1400L);
        when(repository.findById(pedro.getId())).thenReturn(Optional.of(pedro));
        when(fiadoRepository.sumByStatusForDebtor(pedro.getId()))
                .thenReturn(List.of(new ByStatus(FiadoStatus.OPEN, 1400L), new ByStatus(FiadoStatus.FORGIVEN, 500L)));
        when(fiadoRepository.findOpenByDebtor(pedro.getId(), FiadoStatus.OPEN)).thenReturn(List.of(open));

        DebtorDetailResponse response = service.detail(pedro.getId());

        assertThat(response).isEqualTo(new DebtorDetailResponse(pedro.getId(), "Pedro Henrique", 1400L, 0L, 500L, List.of(
                new DebtorOpenFiadoResponse(open.getId(), culto.getId(), "Culto de jovens", LocalDate.of(2026, 11, 16),
                        "Itens da cantina", 1400L))));
    }

    @Test
    @DisplayName("detail de pessoa inexistente: 404")
    void detailNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.detail(id)).isInstanceOf(DebtorNotFoundException.class).hasMessage("Pessoa não encontrada");
    }
}
