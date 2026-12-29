package com.umadjo.api.domain.canteen.service;

import static com.umadjo.api.domain.canteen.service.CanteenFixtures.canteen;
import static com.umadjo.api.domain.canteen.service.CanteenFixtures.debtor;
import static com.umadjo.api.domain.canteen.service.CanteenFixtures.fiado;
import static com.umadjo.api.domain.canteen.service.CanteenFixtures.resolved;
import static com.umadjo.api.domain.canteen.service.CanteenFixtures.transaction;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.umadjo.api.domain.canteen.dto.CanteenDetailResponse;
import com.umadjo.api.domain.canteen.dto.CanteenFiadoResponse;
import com.umadjo.api.domain.canteen.dto.CanteenItemResponse;
import com.umadjo.api.domain.canteen.dto.CanteenListResponse;
import com.umadjo.api.domain.canteen.dto.CanteenRequest;
import com.umadjo.api.domain.canteen.dto.CanteenSummaryResponse;
import com.umadjo.api.domain.canteen.dto.FiadoRequest;
import com.umadjo.api.domain.canteen.entity.Canteen;
import com.umadjo.api.domain.canteen.entity.Debtor;
import com.umadjo.api.domain.canteen.entity.Fiado;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;
import com.umadjo.api.domain.canteen.mapper.CanteenMapper;
import com.umadjo.api.domain.canteen.repository.CanteenRepository;
import com.umadjo.api.domain.canteen.repository.CanteenTotals;
import com.umadjo.api.domain.canteen.repository.CanteenYearTotals;
import com.umadjo.api.domain.canteen.repository.DebtorRepository;
import com.umadjo.api.domain.canteen.repository.FiadoRepository;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.service.TransactionService;
import com.umadjo.api.infra.exception.exceptions.CanteenNotFoundException;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class CanteenServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T15:00:00.123456789Z");
    private static final Instant NOW_MICROS = Instant.parse("2026-11-20T15:00:00.123456Z");
    private static final LocalDate DATE = LocalDate.of(2026, 11, 16);

    record Totals(UUID getId, String getName, LocalDate getDate, long getReceivedCents, long getOpenFiadosCents,
            long getOpenCount, long getResolvedCount) implements CanteenTotals {}

    record YearTotals(long getReceivedCents, long getOpenFiadosCents) implements CanteenYearTotals {}

    @Mock
    private CanteenRepository repository;
    @Mock
    private FiadoRepository fiadoRepository;
    @Mock
    private DebtorRepository debtorRepository;
    @Mock
    private TransactionService transactionService;

    private CanteenService service;

    @BeforeEach
    void setUp() {
        service = serviceWith(Clock.fixed(NOW, TimeConfig.ZONE));
    }

    private CanteenService serviceWith(Clock clock) {
        CanteenMapper mapper = new CanteenMapper();
        DebtorService debtorService = new DebtorService(debtorRepository, fiadoRepository, mapper, clock);
        return new CanteenService(repository, fiadoRepository, debtorService, transactionService, mapper, clock);
    }

    private void saveAssignsId() {
        when(repository.save(any(Canteen.class))).thenAnswer(invocation -> {
            Canteen canteen = invocation.getArgument(0);
            canteen.setId(UUID.randomUUID());
            return canteen;
        });
    }

    private void debtorsExist(Debtor... debtors) {
        for (Debtor debtor : debtors) {
            when(debtorRepository.findByNameKey(debtor.getNameKey())).thenReturn(Optional.of(debtor));
        }
    }

    @SuppressWarnings("unchecked")
    private List<Fiado> savedFiados() {
        ArgumentCaptor<List<Fiado>> captor = ArgumentCaptor.forClass(List.class);
        verify(fiadoRepository).saveAll(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("criar com recebido: lançamento CANTINA/CANTINA na data da cantina, cantina ligada a ele e fiados OPEN")
    void createWithReceived() {
        saveAssignsId();
        Debtor pedro = debtor("Pedro Henrique");
        Debtor julia = debtor("Júlia Ramos");
        debtorsExist(pedro, julia);
        Transaction cantina = transaction(TransactionType.CANTINA, TransactionOrigin.CANTINA, 24500L);
        when(transactionService.createGenerated(any(), anyString(), any(), any(), anyLong())).thenReturn(cantina);
        when(fiadoRepository.findByCanteenForDetail(any(), eq(FiadoStatus.OPEN)))
                .thenAnswer(invocation -> savedFiados());

        CanteenDetailResponse response = service.create(new CanteenRequest("  Culto  de jovens ", DATE, 24500L, List.of(
                new FiadoRequest("Pedro Henrique", "2 salgados", 1400L),
                new FiadoRequest("Júlia Ramos", null, 1000L))));

        verify(transactionService).createGenerated(DATE, "Cantina — Culto de jovens", TransactionType.CANTINA,
                TransactionOrigin.CANTINA, 24500L);
        ArgumentCaptor<Canteen> canteen = ArgumentCaptor.forClass(Canteen.class);
        verify(repository).save(canteen.capture());
        assertThat(canteen.getValue().getName()).isEqualTo("Culto de jovens");
        assertThat(canteen.getValue().getDate()).isEqualTo(DATE);
        assertThat(canteen.getValue().getReceivedCents()).isEqualTo(24500L);
        assertThat(canteen.getValue().getTransactionId()).isEqualTo(cantina.getId());
        assertThat(canteen.getValue().getCreatedAt()).isEqualTo(NOW_MICROS);

        List<Fiado> fiados = savedFiados();
        assertThat(fiados).extracting(Fiado::getDebtor).containsExactly(pedro, julia);
        assertThat(fiados).extracting(Fiado::getDescription).containsExactly("2 salgados", "Itens da cantina");
        assertThat(fiados).allSatisfy(fiado -> {
            assertThat(fiado.getStatus()).isEqualTo(FiadoStatus.OPEN);
            assertThat(fiado.getCanteen()).isSameAs(canteen.getValue());
            assertThat(fiado.getResolvedAt()).isNull();
            assertThat(fiado.getCreatedAt()).isEqualTo(NOW_MICROS);
        });

        assertThat(response.receivedCents()).isEqualTo(24500L);
        assertThat(response.openFiadosCents()).isEqualTo(2400L);
        assertThat(response.totalCents()).isEqualTo(26900L);
        assertThat(response.openCount()).isEqualTo(2L);
        assertThat(response.resolvedCount()).isZero();
        assertThat(response.fiados()).hasSize(2);
    }

    @Test
    @DisplayName("criar sem recebido: nenhum lançamento, cantina sem transactionId")
    void createWithoutReceived() {
        saveAssignsId();
        debtorsExist(debtor("Pedro Henrique"));

        service.create(new CanteenRequest("Culto", DATE, 0L, List.of(new FiadoRequest("Pedro Henrique", null, 1400L))));

        verifyNoInteractions(transactionService);
        ArgumentCaptor<Canteen> canteen = ArgumentCaptor.forClass(Canteen.class);
        verify(repository).save(canteen.capture());
        assertThat(canteen.getValue().getTransactionId()).isNull();
        assertThat(canteen.getValue().getReceivedCents()).isZero();
    }

    @Test
    @DisplayName("criar com o mesmo nome repetido (acento e caixa diferentes): uma pessoa só para os dois fiados")
    void createRepeatedName() {
        saveAssignsId();
        Debtor julia = debtor("Júlia Ramos");
        when(debtorRepository.findByNameKey("julia ramos")).thenReturn(Optional.empty(), Optional.of(julia));
        when(debtorRepository.insertIfAbsent(any(), anyString(), anyString(), any())).thenReturn(1);

        service.create(new CanteenRequest("Culto", DATE, 0L, List.of(
                new FiadoRequest("Júlia Ramos", null, 1000L),
                new FiadoRequest("julia  RAMOS", null, 500L))));

        verify(debtorRepository).insertIfAbsent(any(), eq("Júlia Ramos"), eq("julia ramos"), any());
        assertThat(savedFiados()).extracting(Fiado::getDebtor).containsExactly(julia, julia);
    }

    @Test
    @DisplayName("adicionar fiado: reaproveita a pessoa pelo nome normalizado e devolve o fiado com o nome cadastrado")
    void addFiado() {
        Canteen culto = canteen("Culto de jovens", DATE, 24500L);
        Debtor pedro = debtor("Pedro Henrique");
        when(repository.findById(culto.getId())).thenReturn(Optional.of(culto));
        debtorsExist(pedro);
        when(fiadoRepository.save(any(Fiado.class))).thenAnswer(invocation -> {
            Fiado fiado = invocation.getArgument(0);
            fiado.setId(UUID.randomUUID());
            return fiado;
        });

        CanteenFiadoResponse response = service.addFiado(culto.getId(), new FiadoRequest("pedro  henrique", null, 500L));

        assertThat(response.debtorId()).isEqualTo(pedro.getId());
        assertThat(response.debtorName()).isEqualTo("Pedro Henrique");
        assertThat(response.description()).isEqualTo("Itens da cantina");
        assertThat(response.amountCents()).isEqualTo(500L);
        assertThat(response.status()).isEqualTo(FiadoStatus.OPEN);
        assertThat(response.resolvedAt()).isNull();
        verify(debtorRepository, never()).insertIfAbsent(any(), any(), any(), any());
    }

    @Test
    @DisplayName("adicionar fiado em cantina inexistente: 404 sem criar pessoa")
    void addFiadoNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addFiado(id, new FiadoRequest("Pedro", null, 1L)))
                .isInstanceOf(CanteenNotFoundException.class)
                .hasMessage("Cantina não encontrada");
        verifyNoInteractions(debtorRepository);
        verify(fiadoRepository, never()).save(any());
    }

    @Test
    @DisplayName("listar: resumo e itens das somas do banco, total = recebido + fiados em aberto")
    void list() {
        UUID id = UUID.randomUUID();
        when(repository.sumYear(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31))).thenReturn(new YearTotals(24500L, 1400L));
        when(repository.findTotalsBetween(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), FiadoStatus.OPEN))
                .thenReturn(List.of(new Totals(id, "Culto de jovens", DATE, 24500L, 1400L, 1L, 0L)));

        CanteenListResponse response = service.list(2026);

        assertThat(response).isEqualTo(new CanteenListResponse(2026, new CanteenSummaryResponse(24500L, 1400L, 25900L),
                List.of(new CanteenItemResponse(id, "Culto de jovens", DATE, 24500L, 1400L, 25900L, 1L, 0L))));
    }

    @Test
    @DisplayName("listar sem ano: ano atual no fuso de São Paulo (01/01 às 02h UTC ainda é o ano anterior)")
    void listDefaultYear() {
        service = serviceWith(Clock.fixed(Instant.parse("2026-01-01T02:00:00Z"), TimeConfig.ZONE));
        when(repository.sumYear(any(), any())).thenReturn(new YearTotals(0L, 0L));

        CanteenListResponse response = service.list(null);

        assertThat(response.year()).isEqualTo(2025);
        verify(repository).findTotalsBetween(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31), FiadoStatus.OPEN);
    }

    @Test
    @DisplayName("detalhe: totais contam só os fiados em aberto; resolvidos entram na lista e no resolvedCount")
    void detail() {
        Canteen culto = canteen("Culto de jovens", DATE, 25500L);
        Debtor pedro = debtor("Pedro Henrique");
        Debtor julia = debtor("Júlia Ramos");
        Fiado open = fiado(culto, pedro, 1400L);
        Fiado paid = resolved(culto, julia, 1000L, FiadoStatus.PAID, NOW_MICROS);
        Fiado forgiven = resolved(culto, pedro, 300L, FiadoStatus.FORGIVEN, NOW_MICROS);
        when(repository.findById(culto.getId())).thenReturn(Optional.of(culto));
        when(fiadoRepository.findByCanteenForDetail(culto.getId(), FiadoStatus.OPEN)).thenReturn(List.of(open, paid, forgiven));

        CanteenDetailResponse response = service.detail(culto.getId());

        assertThat(response.receivedCents()).isEqualTo(25500L);
        assertThat(response.openFiadosCents()).isEqualTo(1400L);
        assertThat(response.totalCents()).isEqualTo(26900L);
        assertThat(response.openCount()).isEqualTo(1L);
        assertThat(response.resolvedCount()).isEqualTo(2L);
        assertThat(response.fiados()).containsExactly(
                new CanteenFiadoResponse(open.getId(), pedro.getId(), "Pedro Henrique", "Itens da cantina", 1400L, FiadoStatus.OPEN, null),
                new CanteenFiadoResponse(paid.getId(), julia.getId(), "Júlia Ramos", "Itens da cantina", 1000L, FiadoStatus.PAID, NOW_MICROS),
                new CanteenFiadoResponse(forgiven.getId(), pedro.getId(), "Pedro Henrique", "Itens da cantina", 300L,
                        FiadoStatus.FORGIVEN, NOW_MICROS));
    }

    @Test
    @DisplayName("detalhe de cantina inexistente: 404")
    void detailNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.detail(id)).isInstanceOf(CanteenNotFoundException.class);
    }
}
