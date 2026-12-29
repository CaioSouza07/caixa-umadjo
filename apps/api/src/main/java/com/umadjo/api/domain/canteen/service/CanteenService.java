package com.umadjo.api.domain.canteen.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.umadjo.api.domain.canteen.dto.CanteenDetailResponse;
import com.umadjo.api.domain.canteen.dto.CanteenFiadoResponse;
import com.umadjo.api.domain.canteen.dto.CanteenListResponse;
import com.umadjo.api.domain.canteen.dto.CanteenRequest;
import com.umadjo.api.domain.canteen.dto.FiadoRequest;
import com.umadjo.api.domain.canteen.entity.Canteen;
import com.umadjo.api.domain.canteen.entity.Debtor;
import com.umadjo.api.domain.canteen.entity.Fiado;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;
import com.umadjo.api.domain.canteen.mapper.CanteenDescriptions;
import com.umadjo.api.domain.canteen.mapper.CanteenMapper;
import com.umadjo.api.domain.canteen.mapper.CanteenText;
import com.umadjo.api.domain.canteen.repository.CanteenRepository;
import com.umadjo.api.domain.canteen.repository.FiadoRepository;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.service.TransactionService;
import com.umadjo.api.infra.exception.exceptions.CanteenNotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CanteenService {

    public static final String NOT_FOUND = "Cantina não encontrada";

    private final CanteenRepository repository;
    private final FiadoRepository fiadoRepository;
    private final DebtorService debtorService;
    private final TransactionService transactionService;
    private final CanteenMapper mapper;
    private final Clock clock;

    @Transactional
    public CanteenDetailResponse create(CanteenRequest request) {
        Instant now = now();
        Canteen canteen = new Canteen(null, request.name(), request.date(), request.receivedCents(), null, now);
        if (request.receivedCents() > 0) {
            Transaction transaction = transactionService.createGenerated(request.date(),
                    CanteenDescriptions.canteen(request.name()), TransactionType.CANTINA, TransactionOrigin.CANTINA,
                    request.receivedCents());
            canteen.setTransactionId(transaction.getId());
        }
        Canteen saved = repository.save(canteen);

        Map<String, Debtor> debtors = debtorService.resolve(request.fiados().stream().map(FiadoRequest::debtorName).toList());
        List<Fiado> fiados = request.fiados().stream()
                .map(fiado -> newFiado(saved, debtors.get(CanteenText.key(fiado.debtorName())), fiado, now))
                .toList();
        fiadoRepository.saveAll(fiados);
        return mapper.toDetail(saved, fiadoRepository.findByCanteenForDetail(saved.getId(), FiadoStatus.OPEN));
    }

    @Transactional
    public CanteenFiadoResponse addFiado(UUID canteenId, FiadoRequest request) {
        Canteen canteen = load(canteenId);
        Debtor debtor = debtorService.resolve(List.of(request.debtorName())).get(CanteenText.key(request.debtorName()));
        return mapper.toCanteenFiado(fiadoRepository.save(newFiado(canteen, debtor, request, now())));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CanteenListResponse list(Integer year) {
        int selected = year == null ? Year.now(clock).getValue() : year;
        LocalDate start = LocalDate.of(selected, 1, 1);
        LocalDate end = LocalDate.of(selected, 12, 31);
        return new CanteenListResponse(selected,
                mapper.toSummary(repository.sumYear(start, end)),
                repository.findTotalsBetween(start, end, FiadoStatus.OPEN).stream().map(mapper::toItem).toList());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CanteenDetailResponse detail(UUID id) {
        Canteen canteen = load(id);
        return mapper.toDetail(canteen, fiadoRepository.findByCanteenForDetail(id, FiadoStatus.OPEN));
    }

    private Canteen load(UUID id) {
        return repository.findById(id).orElseThrow(() -> new CanteenNotFoundException(NOT_FOUND));
    }

    private static Fiado newFiado(Canteen canteen, Debtor debtor, FiadoRequest request, Instant now) {
        return new Fiado(null, canteen, debtor, request.description(), request.amountCents(), FiadoStatus.OPEN, null, null, now);
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }
}
