package com.umadjo.api.domain.transaction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import com.umadjo.api.domain.settings.service.CashSettingsService;
import com.umadjo.api.domain.transaction.dto.TransactionRequest;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.MonthSummary;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.PeriodSummary;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.mapper.TransactionMapper;
import com.umadjo.api.domain.transaction.repository.DailyTotals;
import com.umadjo.api.domain.transaction.repository.MonthlyTotals;
import com.umadjo.api.domain.transaction.repository.TransactionRepository;
import com.umadjo.api.infra.exception.exceptions.InvalidPeriodException;
import com.umadjo.api.infra.exception.exceptions.TransactionNotEditableException;
import com.umadjo.api.infra.exception.exceptions.TransactionNotFoundException;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T15:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, TimeConfig.ZONE);
    private static final String NOT_EDITABLE = "Este lançamento foi gerado pela Cantina. Altere pela tela Cantina.";

    record Month(int getYear, int getMonth, long getInCents, long getOutCents, long getCantinaCents, long getCount)
            implements MonthlyTotals {}

    record Day(int getDay, long getInCents, long getOutCents) implements DailyTotals {}

    @Mock
    private TransactionRepository repository;
    @Mock
    private CashSettingsService cashSettingsService;

    private TransactionService service;

    @BeforeEach
    void setUp() {
        service = new TransactionService(repository, new TransactionMapper(), cashSettingsService, CLOCK);
    }

    private static Transaction existing(TransactionOrigin origin) {
        var created = Instant.parse("2026-11-01T10:00:00Z");
        return new Transaction(UUID.randomUUID(), LocalDate.of(2026, 11, 1), "Antiga", "antiga", TransactionType.IN, origin,
                100L, created, created);
    }

    private void saveReturnsArgument() {
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction transaction = invocation.getArgument(0);
            if (transaction.getId() == null) {
                transaction.setId(UUID.randomUUID());
            }
            return transaction;
        });
    }

    @Test
    @DisplayName("create: salva como MANUAL, com descrição normalizada, chave de busca e datas do Clock")
    void create() {
        saveReturnsArgument();

        var response = service.create(new TransactionRequest(LocalDate.of(2026, 11, 15), "  Oferta   do  Culto de JOVENS ", "IN", 35000L));

        var captor = ArgumentCaptor.forClass(Transaction.class);
        verify(repository).save(captor.capture());
        Transaction saved = captor.getValue();
        assertThat(saved.getDescription()).isEqualTo("Oferta do Culto de JOVENS");
        assertThat(saved.getDescriptionSearch()).isEqualTo("oferta do culto de jovens");
        assertThat(saved.getOrigin()).isEqualTo(TransactionOrigin.MANUAL);
        assertThat(saved.getType()).isEqualTo(TransactionType.IN);
        assertThat(saved.getAmountCents()).isEqualTo(35000L);
        assertThat(saved.getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getUpdatedAt()).isEqualTo(NOW);
        assertThat(response.id()).isNotNull();
        assertThat(response.origin()).isEqualTo(TransactionOrigin.MANUAL);
        assertThat(response.description()).isEqualTo("Oferta do Culto de JOVENS");
    }

    @Test
    @DisplayName("create: datas truncadas em microssegundos, a precisão do TIMESTAMPTZ")
    void createTruncatesToMicros() {
        service = new TransactionService(repository, new TransactionMapper(), cashSettingsService,
                Clock.fixed(Instant.parse("2026-11-20T15:00:00.123456789Z"), TimeConfig.ZONE));
        saveReturnsArgument();

        var response = service.create(new TransactionRequest(LocalDate.of(2026, 11, 15), "Oferta", "IN", 100L));

        assertThat(response.createdAt()).isEqualTo(Instant.parse("2026-11-20T15:00:00.123456Z"));
        assertThat(response.updatedAt()).isEqualTo(response.createdAt());
    }

    @Test
    @DisplayName("findById: devolve o lançamento ou 404")
    void findById() {
        Transaction transaction = existing(TransactionOrigin.CANTINA);
        when(repository.findById(transaction.getId())).thenReturn(Optional.of(transaction));
        UUID missing = UUID.randomUUID();
        when(repository.findById(missing)).thenReturn(Optional.empty());

        assertThat(service.findById(transaction.getId()).id()).isEqualTo(transaction.getId());
        assertThatThrownBy(() -> service.findById(missing))
                .isInstanceOf(TransactionNotFoundException.class)
                .hasMessage("Lançamento não encontrado");
    }

    @Test
    @DisplayName("update: altera os campos, mantém createdAt e origin e atualiza updatedAt")
    void update() {
        Transaction transaction = existing(TransactionOrigin.MANUAL);
        Instant created = transaction.getCreatedAt();
        when(repository.findById(transaction.getId())).thenReturn(Optional.of(transaction));
        saveReturnsArgument();

        var response = service.update(transaction.getId(), new TransactionRequest(LocalDate.of(2026, 11, 10), "Aluguel  do salão", "OUT", 20000L));

        assertThat(response.description()).isEqualTo("Aluguel do salão");
        assertThat(response.type()).isEqualTo(TransactionType.OUT);
        assertThat(response.amountCents()).isEqualTo(20000L);
        assertThat(response.date()).isEqualTo(LocalDate.of(2026, 11, 10));
        assertThat(response.origin()).isEqualTo(TransactionOrigin.MANUAL);
        assertThat(response.createdAt()).isEqualTo(created);
        assertThat(response.updatedAt()).isEqualTo(NOW);
        assertThat(transaction.getDescriptionSearch()).isEqualTo("aluguel do salao");
    }

    @Test
    @DisplayName("update e delete de lançamento inexistente: 404 sem salvar nem apagar")
    void notFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());
        var request = new TransactionRequest(LocalDate.of(2026, 11, 10), "x", "IN", 1L);

        assertThatThrownBy(() -> service.update(id, request)).isInstanceOf(TransactionNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(TransactionNotFoundException.class);
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any(Transaction.class));
    }

    @Test
    @DisplayName("update e delete de lançamento CANTINA ou FIADO: 409 sem salvar nem apagar")
    void notEditable() {
        var request = new TransactionRequest(LocalDate.of(2026, 11, 10), "x", "IN", 1L);
        for (TransactionOrigin origin : new TransactionOrigin[] { TransactionOrigin.CANTINA, TransactionOrigin.FIADO }) {
            Transaction transaction = existing(origin);
            when(repository.findById(transaction.getId())).thenReturn(Optional.of(transaction));

            assertThatThrownBy(() -> service.update(transaction.getId(), request))
                    .as(origin.name())
                    .isInstanceOf(TransactionNotEditableException.class)
                    .hasMessage(NOT_EDITABLE);
            assertThatThrownBy(() -> service.delete(transaction.getId()))
                    .as(origin.name())
                    .isInstanceOf(TransactionNotEditableException.class)
                    .hasMessage(NOT_EDITABLE);
            assertThat(transaction.getDescription()).isEqualTo("Antiga");
        }
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any(Transaction.class));
    }

    @Test
    @DisplayName("delete de lançamento MANUAL apaga de vez")
    void delete() {
        Transaction transaction = existing(TransactionOrigin.MANUAL);
        when(repository.findById(transaction.getId())).thenReturn(Optional.of(transaction));

        service.delete(transaction.getId());

        verify(repository).delete(transaction);
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("list: pagina na ordem date desc, createdAt desc e monta a resposta paginada")
    void list() {
        Transaction transaction = existing(TransactionOrigin.MANUAL);
        when(repository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(transaction), invocation.getArgument(1), 51));

        var response = service.list("2026-10", "2026-11", TransactionType.IN, "culto", 1, 50);

        var pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(any(Specification.class), pageable.capture());
        assertThat(pageable.getValue()).isEqualTo(PageRequest.of(1, 50,
                Sort.by(Sort.Order.desc("date"), Sort.Order.desc("createdAt"))));
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).id()).isEqualTo(transaction.getId());
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(50);
        assertThat(response.totalItems()).isEqualTo(51);
        assertThat(response.totalPages()).isEqualTo(2);
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("list: sem filtros também consulta, e período inválido para antes de consultar")
    void listPeriodValidation() {
        when(repository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(), invocation.getArgument(1), 0));

        var response = service.list(null, null, null, null, 0, 50);
        assertThat(response.items()).isEmpty();
        assertThat(response.totalPages()).isZero();

        assertThatThrownBy(() -> service.list("2026-11", null, null, null, 0, 50))
                .isInstanceOf(InvalidPeriodException.class)
                .hasMessage("Período inválido. Use o formato AAAA-MM.");
        assertThatThrownBy(() -> service.list("2026-11", "2026-12", null, null, 0, 50))
                .hasMessage("O período não pode passar do mês atual.");
        verify(repository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("summary: soma o saldo de abertura ao acumulado antes do período e ao total")
    void summary() {
        when(cashSettingsService.getOpeningBalanceCents()).thenReturn(35000L);
        when(repository.sumBalanceBefore(LocalDate.of(2026, 9, 1))).thenReturn(10000L);
        when(repository.sumBalance()).thenReturn(85000L);
        when(repository.sumByMonth(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 11, 30))).thenReturn(List.of(
                new Month(2026, 9, 60000, 10000, 5000, 3),
                new Month(2026, 11, 0, 20000, 0, 1)));

        var summary = service.summary("2026-09", "2026-11");

        assertThat(summary.currentBalanceCents()).isEqualTo(120000L);
        assertThat(summary.period()).isEqualTo(new PeriodSummary(45000, 60000, 30000, 5000, 75000, 4));
        assertThat(summary.months()).containsExactly(
                new MonthSummary("2026-09", 60000, 10000, 50000, 95000),
                new MonthSummary("2026-10", 0, 0, 0, 95000),
                new MonthSummary("2026-11", 0, 20000, -20000, 75000));
        assertThat(summary.weeks()).isEmpty();
        verify(repository, never()).sumByDay(any(), any());
    }

    @Test
    @DisplayName("summary de um mês só: busca os totais por dia e devolve as semanas")
    void summarySingleMonth() {
        when(cashSettingsService.getOpeningBalanceCents()).thenReturn(0L);
        when(repository.sumBalanceBefore(LocalDate.of(2026, 11, 1))).thenReturn(0L);
        when(repository.sumBalance()).thenReturn(800L);
        when(repository.sumByMonth(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(List.of(new Month(2026, 11, 1000, 200, 0, 2)));
        when(repository.sumByDay(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(List.of(new Day(2, 1000, 0), new Day(17, 0, 200)));

        var summary = service.summary("2026-11", "2026-11");

        assertThat(summary.weeks()).hasSize(4);
        assertThat(summary.weeks().get(0).inCents()).isEqualTo(1000);
        assertThat(summary.weeks().get(2).outCents()).isEqualTo(200);
        assertThat(summary.period().closingBalanceCents()).isEqualTo(800);
    }

    @Test
    @DisplayName("summary exige from e to válidos e não consulta o banco se o período for inválido")
    void summaryInvalidPeriod() {
        assertThatThrownBy(() -> service.summary(null, "2026-11")).hasMessage("Período inválido. Use o formato AAAA-MM.");
        assertThatThrownBy(() -> service.summary("2026-11", null)).hasMessage("Período inválido. Use o formato AAAA-MM.");
        assertThatThrownBy(() -> service.summary("2026-11", "2026-01")).hasMessage("O mês inicial precisa vir antes do mês final.");
        assertThatThrownBy(() -> service.summary("2020-01", "2026-11")).hasMessage("O período pode ter no máximo 36 meses.");
        verifyNoInteractions(repository, cashSettingsService);
    }
}
