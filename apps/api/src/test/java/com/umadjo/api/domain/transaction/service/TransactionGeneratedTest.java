package com.umadjo.api.domain.transaction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import com.umadjo.api.domain.attachment.service.AttachmentService;
import com.umadjo.api.domain.settings.service.CashSettingsService;
import com.umadjo.api.domain.transaction.dto.TransactionResponse;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.mapper.TransactionMapper;
import com.umadjo.api.domain.transaction.repository.CanteenLink;
import com.umadjo.api.domain.transaction.repository.TransactionRepository;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class TransactionGeneratedTest {

    private static final Instant NOW = Instant.parse("2026-11-20T15:00:00.123456789Z");
    private static final Clock CLOCK = Clock.fixed(NOW, TimeConfig.ZONE);

    record Link(UUID getTransactionId, UUID getCanteenId) implements CanteenLink {}

    @Mock
    private TransactionRepository repository;
    @Mock
    private CashSettingsService cashSettingsService;
    @Mock
    private AttachmentService attachmentService;

    private TransactionService service;

    @BeforeEach
    void setUp() {
        service = new TransactionService(repository, new TransactionMapper(), cashSettingsService, attachmentService, CLOCK);
    }

    private static Transaction transaction(TransactionOrigin origin) {
        Instant created = Instant.parse("2026-11-16T22:00:00Z");
        TransactionType type = origin == TransactionOrigin.CANTINA ? TransactionType.CANTINA : TransactionType.IN;
        return new Transaction(UUID.randomUUID(), LocalDate.of(2026, 11, 16), "x", "x", type, origin, 100L, created, created, null);
    }

    @Test
    @DisplayName("createGenerated: grava o tipo e a origem pedidos, descrição normalizada, chave de busca e datas do Clock")
    void createGenerated() {
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        String longest = "Fiado pago — " + "N".repeat(80) + " (" + "É".repeat(80) + " · 16/11/2026)";

        Transaction saved = service.createGenerated(LocalDate.of(2026, 11, 16), longest, TransactionType.IN, TransactionOrigin.FIADO, 2200L);

        assertThat(saved.getDate()).isEqualTo(LocalDate.of(2026, 11, 16));
        assertThat(saved.getDescription()).isEqualTo(longest).hasSize(189);
        assertThat(saved.getDescriptionSearch()).isEqualTo(("fiado pago — " + "n".repeat(80) + " (" + "e".repeat(80) + " · 16/11/2026)"));
        assertThat(saved.getType()).isEqualTo(TransactionType.IN);
        assertThat(saved.getOrigin()).isEqualTo(TransactionOrigin.FIADO);
        assertThat(saved.getAmountCents()).isEqualTo(2200L);
        assertThat(saved.getCreatedAt()).isEqualTo(Instant.parse("2026-11-20T15:00:00.123456Z"));
        assertThat(saved.getUpdatedAt()).isEqualTo(saved.getCreatedAt());
    }

    @Test
    @DisplayName("createGenerated: origin MANUAL não é aceita")
    void createGeneratedRejectsManual() {
        assertThatThrownBy(() -> service.createGenerated(LocalDate.of(2026, 11, 16), "x", TransactionType.IN, TransactionOrigin.MANUAL, 1L))
                .isInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).save(any());
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("list: uma consulta só para o canteenId dos lançamentos gerados da página, sem consultar os manuais")
    void listCanteenIds() {
        Transaction manual = transaction(TransactionOrigin.MANUAL);
        Transaction cantina = transaction(TransactionOrigin.CANTINA);
        Transaction fiadoSingle = transaction(TransactionOrigin.FIADO);
        Transaction fiadoMany = transaction(TransactionOrigin.FIADO);
        UUID canteenA = UUID.randomUUID();
        UUID canteenB = UUID.randomUUID();
        when(repository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(invocation ->
                new PageImpl<>(List.of(manual, cantina, fiadoSingle, fiadoMany), invocation.getArgument(1), 4));
        when(repository.findCanteenLinks(anyCollection())).thenReturn(List.of(
                new Link(cantina.getId(), canteenA), new Link(fiadoSingle.getId(), canteenB)));

        List<TransactionResponse> items = service.list(null, null, null, null, 0, 50).items();

        ArgumentCaptor<List<UUID>> ids = ArgumentCaptor.forClass(List.class);
        verify(repository).findCanteenLinks(ids.capture());
        assertThat(ids.getValue()).containsExactly(cantina.getId(), fiadoSingle.getId(), fiadoMany.getId());
        assertThat(items).extracting(TransactionResponse::canteenId).containsExactly(null, canteenA, canteenB, null);
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("list: página só com manuais não consulta canteenId")
    void listOnlyManual() {
        when(repository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(invocation ->
                new PageImpl<>(List.of(transaction(TransactionOrigin.MANUAL)), invocation.getArgument(1), 1));

        assertThat(service.list(null, null, null, null, 0, 50).items()).extracting(TransactionResponse::canteenId).containsOnlyNulls();
        verify(repository, never()).findCanteenLinks(any());
    }

    @Test
    @DisplayName("findById: lançamento gerado traz o canteenId; manual não consulta")
    void findById() {
        Transaction cantina = transaction(TransactionOrigin.CANTINA);
        Transaction manual = transaction(TransactionOrigin.MANUAL);
        UUID canteenId = UUID.randomUUID();
        when(repository.findById(cantina.getId())).thenReturn(Optional.of(cantina));
        when(repository.findById(manual.getId())).thenReturn(Optional.of(manual));
        when(repository.findCanteenLinks(List.of(cantina.getId()))).thenReturn(List.of(new Link(cantina.getId(), canteenId)));

        assertThat(service.findById(cantina.getId()).canteenId()).isEqualTo(canteenId);
        assertThat(service.findById(manual.getId()).canteenId()).isNull();
        verify(repository, never()).findCanteenLinks(List.of(manual.getId()));
    }
}
