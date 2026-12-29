package com.umadjo.api.domain.canteen.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.umadjo.api.domain.canteen.dto.DebtorDetailResponse;
import com.umadjo.api.domain.canteen.dto.DebtorListResponse;
import com.umadjo.api.domain.canteen.dto.DebtorSuggestionResponse;
import com.umadjo.api.domain.canteen.dto.DebtorSummaryResponse;
import com.umadjo.api.domain.canteen.entity.Debtor;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;
import com.umadjo.api.domain.canteen.mapper.CanteenMapper;
import com.umadjo.api.domain.canteen.mapper.CanteenText;
import com.umadjo.api.domain.canteen.repository.DebtorRepository;
import com.umadjo.api.domain.canteen.repository.FiadoRepository;
import com.umadjo.api.domain.canteen.repository.OpenFiadosTotals;
import com.umadjo.api.domain.canteen.repository.StatusTotal;
import com.umadjo.api.infra.exception.exceptions.DebtorNotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DebtorService {

    public static final String NOT_FOUND = "Pessoa não encontrada";
    static final int SUGGESTIONS_LIMIT = 5;

    private final DebtorRepository repository;
    private final FiadoRepository fiadoRepository;
    private final CanteenMapper mapper;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public Map<String, Debtor> resolve(Collection<String> names) {
        Map<String, String> nameByKey = new TreeMap<>();
        for (String name : names) {
            nameByKey.putIfAbsent(CanteenText.key(name), CanteenText.normalize(name));
        }
        Map<String, Debtor> debtors = new HashMap<>();
        nameByKey.forEach((key, name) -> debtors.put(key, resolve(key, name)));
        return debtors;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DebtorListResponse listOpen() {
        OpenFiadosTotals totals = fiadoRepository.sumOpen(FiadoStatus.OPEN);
        return new DebtorListResponse(
                new DebtorSummaryResponse(totals.getTotalOpenCents(), totals.getDebtorsCount()),
                repository.findOpenTotals(FiadoStatus.OPEN, Pageable.unpaged()).stream().map(mapper::toDebtorItem).toList());
    }

    @Transactional(readOnly = true)
    public List<DebtorSuggestionResponse> suggestions(String q) {
        String key = q == null ? "" : CanteenText.key(q);
        Pageable limit = PageRequest.of(0, SUGGESTIONS_LIMIT);
        if (key.isEmpty()) {
            return repository.findOpenTotals(FiadoStatus.OPEN, limit).stream().map(mapper::toSuggestion).toList();
        }
        return repository.findSuggestions("%" + escapeLike(key) + "%", FiadoStatus.OPEN, limit).stream()
                .map(mapper::toSuggestion)
                .toList();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DebtorDetailResponse detail(UUID id) {
        Debtor debtor = load(id);
        Map<FiadoStatus, Long> totals = new HashMap<>();
        for (StatusTotal total : fiadoRepository.sumByStatusForDebtor(id)) {
            totals.put(total.getStatus(), total.getAmountCents());
        }
        return new DebtorDetailResponse(debtor.getId(), debtor.getName(),
                totals.getOrDefault(FiadoStatus.OPEN, 0L),
                totals.getOrDefault(FiadoStatus.PAID, 0L),
                totals.getOrDefault(FiadoStatus.FORGIVEN, 0L),
                fiadoRepository.findOpenByDebtor(id, FiadoStatus.OPEN).stream().map(mapper::toDebtorOpenFiado).toList());
    }

    Debtor load(UUID id) {
        return repository.findById(id).orElseThrow(() -> new DebtorNotFoundException(NOT_FOUND));
    }

    private Debtor resolve(String key, String name) {
        return repository.findByNameKey(key).orElseGet(() -> {
            repository.insertIfAbsent(UUID.randomUUID(), name, key, Instant.now(clock).truncatedTo(ChronoUnit.MICROS));
            return repository.findByNameKey(key)
                    .orElseThrow(() -> new IllegalStateException("Pessoa não encontrada depois de inserir: " + key));
        });
    }

    static String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
