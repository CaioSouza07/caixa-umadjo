package com.umadjo.api.domain.canteen.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.umadjo.api.domain.canteen.dto.ForgiveAllResponse;
import com.umadjo.api.domain.canteen.dto.ForgiveResponse;
import com.umadjo.api.domain.canteen.dto.ReceiveAllResponse;
import com.umadjo.api.domain.canteen.dto.ReceiveResponse;
import com.umadjo.api.domain.canteen.entity.Canteen;
import com.umadjo.api.domain.canteen.entity.Debtor;
import com.umadjo.api.domain.canteen.entity.Fiado;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;
import com.umadjo.api.domain.canteen.mapper.CanteenDescriptions;
import com.umadjo.api.domain.canteen.repository.CanteenRepository;
import com.umadjo.api.domain.canteen.repository.FiadoRepository;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.service.TransactionService;
import com.umadjo.api.infra.exception.exceptions.FiadoAlreadyResolvedException;
import com.umadjo.api.infra.exception.exceptions.FiadoNotFoundException;
import com.umadjo.api.infra.exception.exceptions.NoOpenFiadosException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FiadoService {

    public static final String NOT_FOUND = "Fiado não encontrado";
    public static final String ALREADY_RESOLVED = "Este fiado já foi resolvido.";
    public static final String NO_OPEN_FIADOS = "Nenhum fiado em aberto para esta pessoa.";

    private final FiadoRepository repository;
    private final CanteenRepository canteenRepository;
    private final DebtorService debtorService;
    private final TransactionService transactionService;
    private final Clock clock;

    @Transactional
    public ReceiveResponse receive(UUID id) {
        Fiado fiado = loadOpenForUpdate(id);
        Canteen canteen = fiado.getCanteen();
        String description = CanteenDescriptions.fiadoPaid(fiado.getDebtor().getName(), canteen.getName(), canteen.getDate());
        Transaction transaction = createPayment(description, fiado.getAmountCents());
        fiado.pay(transaction.getId(), now());
        repository.save(fiado);
        canteenRepository.addReceived(canteen.getId(), fiado.getAmountCents());
        return new ReceiveResponse(transaction.getId(), fiado.getAmountCents());
    }

    @Transactional
    public ForgiveResponse forgive(UUID id) {
        Fiado fiado = loadOpenForUpdate(id);
        fiado.forgive(now());
        repository.save(fiado);
        return new ForgiveResponse(fiado.getAmountCents());
    }

    @Transactional
    public ReceiveAllResponse receiveAll(UUID debtorId) {
        Debtor debtor = debtorService.load(debtorId);
        List<Fiado> fiados = loadOpenForUpdate(debtor);
        long totalCents = total(fiados);
        String description;
        if (fiados.size() == 1) {
            Canteen canteen = fiados.get(0).getCanteen();
            description = CanteenDescriptions.fiadoPaid(debtor.getName(), canteen.getName(), canteen.getDate());
        } else {
            description = CanteenDescriptions.fiadosPaid(debtor.getName(), fiados.size());
        }
        Transaction transaction = createPayment(description, totalCents);
        Instant now = now();
        Map<UUID, Long> receivedByCanteen = new TreeMap<>();
        for (Fiado fiado : fiados) {
            fiado.pay(transaction.getId(), now);
            receivedByCanteen.merge(fiado.getCanteen().getId(), fiado.getAmountCents(), Long::sum);
        }
        repository.saveAll(fiados);
        receivedByCanteen.forEach(canteenRepository::addReceived);
        return new ReceiveAllResponse(transaction.getId(), totalCents, fiados.size());
    }

    @Transactional
    public ForgiveAllResponse forgiveAll(UUID debtorId) {
        Debtor debtor = debtorService.load(debtorId);
        List<Fiado> fiados = loadOpenForUpdate(debtor);
        Instant now = now();
        fiados.forEach(fiado -> fiado.forgive(now));
        repository.saveAll(fiados);
        return new ForgiveAllResponse(total(fiados), fiados.size());
    }

    private Fiado loadOpenForUpdate(UUID id) {
        Fiado fiado = repository.findByIdForUpdate(id).orElseThrow(() -> new FiadoNotFoundException(NOT_FOUND));
        if (!fiado.isOpen()) {
            throw new FiadoAlreadyResolvedException(ALREADY_RESOLVED);
        }
        return fiado;
    }

    private List<Fiado> loadOpenForUpdate(Debtor debtor) {
        List<Fiado> fiados = repository.findByDebtorAndStatusForUpdate(debtor.getId(), FiadoStatus.OPEN);
        if (fiados.isEmpty()) {
            throw new NoOpenFiadosException(NO_OPEN_FIADOS);
        }
        return fiados;
    }

    private Transaction createPayment(String description, long amountCents) {
        return transactionService.createGenerated(LocalDate.now(clock), description, TransactionType.IN,
                TransactionOrigin.FIADO, amountCents);
    }

    private static long total(List<Fiado> fiados) {
        return fiados.stream().mapToLong(Fiado::getAmountCents).sum();
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }
}
