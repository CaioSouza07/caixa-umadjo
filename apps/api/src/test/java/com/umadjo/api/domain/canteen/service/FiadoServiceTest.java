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
import static org.mockito.Mockito.inOrder;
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
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.umadjo.api.domain.canteen.dto.ForgiveAllResponse;
import com.umadjo.api.domain.canteen.dto.ForgiveResponse;
import com.umadjo.api.domain.canteen.dto.ReceiveAllResponse;
import com.umadjo.api.domain.canteen.dto.ReceiveResponse;
import com.umadjo.api.domain.canteen.entity.Canteen;
import com.umadjo.api.domain.canteen.entity.Debtor;
import com.umadjo.api.domain.canteen.entity.Fiado;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;
import com.umadjo.api.domain.canteen.mapper.CanteenMapper;
import com.umadjo.api.domain.canteen.repository.CanteenRepository;
import com.umadjo.api.domain.canteen.repository.DebtorRepository;
import com.umadjo.api.domain.canteen.repository.FiadoRepository;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.service.TransactionService;
import com.umadjo.api.infra.exception.exceptions.DebtorNotFoundException;
import com.umadjo.api.infra.exception.exceptions.FiadoAlreadyResolvedException;
import com.umadjo.api.infra.exception.exceptions.FiadoNotFoundException;
import com.umadjo.api.infra.exception.exceptions.NoOpenFiadosException;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class FiadoServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-21T02:30:00.123456789Z");
    private static final Instant NOW_MICROS = Instant.parse("2026-11-21T02:30:00.123456Z");
    private static final LocalDate TODAY_IN_SAO_PAULO = LocalDate.of(2026, 11, 20);
    private static final Clock CLOCK = Clock.fixed(NOW, TimeConfig.ZONE);

    @Mock
    private FiadoRepository repository;
    @Mock
    private CanteenRepository canteenRepository;
    @Mock
    private DebtorRepository debtorRepository;
    @Mock
    private TransactionService transactionService;

    private FiadoService service;

    private final Canteen culto = canteen("Culto de jovens", LocalDate.of(2026, 11, 16), 24500L);
    private final Debtor julia = debtor("Júlia Ramos");

    @BeforeEach
    void setUp() {
        DebtorService debtorService = new DebtorService(debtorRepository, repository, new CanteenMapper(), CLOCK);
        service = new FiadoService(repository, canteenRepository, debtorService, transactionService, CLOCK);
    }

    private Transaction paymentReturned(long amountCents) {
        Transaction payment = transaction(TransactionType.IN, TransactionOrigin.FIADO, amountCents);
        when(transactionService.createGenerated(any(), anyString(), any(), any(), anyLong())).thenReturn(payment);
        return payment;
    }

    @Test
    @DisplayName("receber: lançamento IN/FIADO com a data de hoje (SP) e a descrição da issue, fiado PAID e Recebido somado")
    void receive() {
        Fiado fiado = fiado(culto, julia, 1000L);
        when(repository.findByIdForUpdate(fiado.getId())).thenReturn(Optional.of(fiado));
        Transaction payment = paymentReturned(1000L);

        ReceiveResponse response = service.receive(fiado.getId());

        verify(transactionService).createGenerated(TODAY_IN_SAO_PAULO, "Fiado pago — Júlia Ramos (Culto de jovens · 16/11/2026)",
                TransactionType.IN, TransactionOrigin.FIADO, 1000L);
        assertThat(fiado.getStatus()).isEqualTo(FiadoStatus.PAID);
        assertThat(fiado.getResolvedAt()).isEqualTo(NOW_MICROS);
        assertThat(fiado.getPaymentTransactionId()).isEqualTo(payment.getId());
        verify(repository).save(fiado);
        verify(canteenRepository).addReceived(culto.getId(), 1000L);
        assertThat(response).isEqualTo(new ReceiveResponse(payment.getId(), 1000L));
    }

    @Test
    @DisplayName("receber fiado já pago ou perdoado: 409 sem lançar no caixa nem mexer no Recebido")
    void receiveAlreadyResolved() {
        for (FiadoStatus status : List.of(FiadoStatus.PAID, FiadoStatus.FORGIVEN)) {
            Fiado fiado = resolved(culto, julia, 1000L, status, NOW);
            when(repository.findByIdForUpdate(fiado.getId())).thenReturn(Optional.of(fiado));

            assertThatThrownBy(() -> service.receive(fiado.getId()))
                    .isInstanceOf(FiadoAlreadyResolvedException.class)
                    .hasMessage("Este fiado já foi resolvido.");
        }
        verifyNoInteractions(transactionService, canteenRepository);
    }

    @Test
    @DisplayName("receber e perdoar fiado inexistente: 404")
    void notFound() {
        UUID id = UUID.randomUUID();
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.receive(id)).isInstanceOf(FiadoNotFoundException.class).hasMessage("Fiado não encontrado");
        assertThatThrownBy(() -> service.forgive(id)).isInstanceOf(FiadoNotFoundException.class);
        verifyNoInteractions(transactionService, canteenRepository);
    }

    @Test
    @DisplayName("perdoar: fiado FORGIVEN, nada entra no caixa nem no Recebido")
    void forgive() {
        Fiado fiado = fiado(culto, julia, 1000L);
        when(repository.findByIdForUpdate(fiado.getId())).thenReturn(Optional.of(fiado));

        ForgiveResponse response = service.forgive(fiado.getId());

        assertThat(fiado.getStatus()).isEqualTo(FiadoStatus.FORGIVEN);
        assertThat(fiado.getResolvedAt()).isEqualTo(NOW_MICROS);
        assertThat(fiado.getPaymentTransactionId()).isNull();
        verify(repository).save(fiado);
        verifyNoInteractions(transactionService, canteenRepository);
        assertThat(response).isEqualTo(new ForgiveResponse(1000L));
    }

    @Test
    @DisplayName("perdoar fiado já resolvido: 409")
    void forgiveAlreadyResolved() {
        Fiado fiado = resolved(culto, julia, 1000L, FiadoStatus.FORGIVEN, NOW);
        when(repository.findByIdForUpdate(fiado.getId())).thenReturn(Optional.of(fiado));

        assertThatThrownBy(() -> service.forgive(fiado.getId())).isInstanceOf(FiadoAlreadyResolvedException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("receber tudo com fiados de cantinas diferentes: um lançamento com o total e cada cantina recebe a sua parte, em ordem de id")
    void receiveAllAcrossCanteens() {
        Debtor pedro = debtor("Pedro Henrique");
        Canteen first = canteen(new UUID(0, 1), "Culto de jovens", LocalDate.of(2026, 11, 16));
        Canteen second = canteen(new UUID(0, 2), "Ensaio", LocalDate.of(2026, 11, 23));
        List<Fiado> fiados = List.of(fiado(second, pedro, 500L), fiado(first, pedro, 1400L), fiado(second, pedro, 300L));
        when(debtorRepository.findById(pedro.getId())).thenReturn(Optional.of(pedro));
        when(repository.findByDebtorAndStatusForUpdate(pedro.getId(), FiadoStatus.OPEN)).thenReturn(fiados);
        Transaction payment = paymentReturned(2200L);

        ReceiveAllResponse response = service.receiveAll(pedro.getId());

        verify(transactionService).createGenerated(TODAY_IN_SAO_PAULO, "Fiado pago — Pedro Henrique (3 fiados)", TransactionType.IN,
                TransactionOrigin.FIADO, 2200L);
        assertThat(fiados).allSatisfy(fiado -> {
            assertThat(fiado.getStatus()).isEqualTo(FiadoStatus.PAID);
            assertThat(fiado.getPaymentTransactionId()).isEqualTo(payment.getId());
            assertThat(fiado.getResolvedAt()).isEqualTo(NOW_MICROS);
        });
        InOrder order = inOrder(canteenRepository);
        order.verify(canteenRepository).addReceived(first.getId(), 1400L);
        order.verify(canteenRepository).addReceived(second.getId(), 800L);
        order.verifyNoMoreInteractions();
        verify(repository).saveAll(fiados);
        assertThat(response).isEqualTo(new ReceiveAllResponse(payment.getId(), 2200L, 3));
    }

    @Test
    @DisplayName("receber tudo com um fiado só: usa a descrição de item único")
    void receiveAllSingle() {
        Fiado fiado = fiado(culto, julia, 1000L);
        when(debtorRepository.findById(julia.getId())).thenReturn(Optional.of(julia));
        when(repository.findByDebtorAndStatusForUpdate(julia.getId(), FiadoStatus.OPEN)).thenReturn(List.of(fiado));
        paymentReturned(1000L);

        assertThat(service.receiveAll(julia.getId()).count()).isEqualTo(1);

        verify(transactionService).createGenerated(TODAY_IN_SAO_PAULO, "Fiado pago — Júlia Ramos (Culto de jovens · 16/11/2026)",
                TransactionType.IN, TransactionOrigin.FIADO, 1000L);
        verify(canteenRepository).addReceived(culto.getId(), 1000L);
    }

    @Test
    @DisplayName("receber tudo e perdoar tudo sem fiado aberto: 409 sem lançar nada")
    void allWithoutOpenFiados() {
        when(debtorRepository.findById(julia.getId())).thenReturn(Optional.of(julia));
        when(repository.findByDebtorAndStatusForUpdate(julia.getId(), FiadoStatus.OPEN)).thenReturn(List.of());

        assertThatThrownBy(() -> service.receiveAll(julia.getId()))
                .isInstanceOf(NoOpenFiadosException.class)
                .hasMessage("Nenhum fiado em aberto para esta pessoa.");
        assertThatThrownBy(() -> service.forgiveAll(julia.getId())).isInstanceOf(NoOpenFiadosException.class);
        verifyNoInteractions(transactionService, canteenRepository);
    }

    @Test
    @DisplayName("receber tudo e perdoar tudo de pessoa inexistente: 404 antes de travar fiados")
    void allDebtorNotFound() {
        UUID id = UUID.randomUUID();
        when(debtorRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.receiveAll(id)).isInstanceOf(DebtorNotFoundException.class).hasMessage("Pessoa não encontrada");
        assertThatThrownBy(() -> service.forgiveAll(id)).isInstanceOf(DebtorNotFoundException.class);
        verify(repository, never()).findByDebtorAndStatusForUpdate(any(), any());
        verifyNoInteractions(transactionService);
    }

    @Test
    @DisplayName("perdoar tudo: todos FORGIVEN, devolve total e quantidade, sem lançamento nem Recebido")
    void forgiveAll() {
        Debtor pedro = debtor("Pedro Henrique");
        Canteen other = canteen("Ensaio", LocalDate.of(2026, 11, 23), 0L);
        List<Fiado> fiados = List.of(fiado(culto, pedro, 1400L), fiado(other, pedro, 500L));
        when(debtorRepository.findById(pedro.getId())).thenReturn(Optional.of(pedro));
        when(repository.findByDebtorAndStatusForUpdate(pedro.getId(), FiadoStatus.OPEN)).thenReturn(fiados);

        ForgiveAllResponse response = service.forgiveAll(pedro.getId());

        assertThat(fiados).allSatisfy(fiado -> {
            assertThat(fiado.getStatus()).isEqualTo(FiadoStatus.FORGIVEN);
            assertThat(fiado.getResolvedAt()).isEqualTo(NOW_MICROS);
        });
        verify(repository).saveAll(fiados);
        verifyNoInteractions(transactionService, canteenRepository);
        assertThat(response).isEqualTo(new ForgiveAllResponse(1900L, 2));
    }
}
