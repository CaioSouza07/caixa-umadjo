package com.umadjo.api.domain.transaction.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.umadjo.api.domain.attachment.entity.Attachment;
import com.umadjo.api.domain.attachment.service.AttachmentService;
import com.umadjo.api.domain.settings.service.CashSettingsService;
import com.umadjo.api.domain.transaction.dto.TransactionPageResponse;
import com.umadjo.api.domain.transaction.dto.TransactionRequest;
import com.umadjo.api.domain.transaction.dto.TransactionResponse;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.mapper.TransactionMapper;
import com.umadjo.api.domain.transaction.repository.DailyTotals;
import com.umadjo.api.domain.transaction.repository.MonthlyTotals;
import com.umadjo.api.domain.transaction.repository.TransactionRepository;
import com.umadjo.api.domain.transaction.repository.TransactionSpecifications;
import com.umadjo.api.infra.exception.exceptions.AttachmentNotFoundException;
import com.umadjo.api.infra.exception.exceptions.TransactionNotEditableException;
import com.umadjo.api.infra.exception.exceptions.TransactionNotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransactionService {

    static final Sort ORDER = Sort.by(Sort.Order.desc("date"), Sort.Order.desc("createdAt"));

    private final TransactionRepository repository;
    private final TransactionMapper mapper;
    private final CashSettingsService cashSettingsService;
    private final AttachmentService attachmentService;
    private final Clock clock;

    @Transactional
    public TransactionResponse create(TransactionRequest request) {
        Transaction transaction = new Transaction();
        mapper.apply(request, transaction);
        transaction.setOrigin(TransactionOrigin.MANUAL);
        Instant now = now();
        transaction.setCreatedAt(now);
        transaction.setUpdatedAt(now);
        return mapper.toResponse(repository.save(transaction));
    }

    @Transactional(readOnly = true)
    public TransactionResponse findById(UUID id) {
        return mapper.toResponse(load(id));
    }

    @Transactional
    public TransactionResponse update(UUID id, TransactionRequest request) {
        Transaction transaction = loadEditable(id);
        mapper.apply(request, transaction);
        transaction.setUpdatedAt(now());
        return mapper.toResponse(repository.save(transaction));
    }

    @Transactional
    public void delete(UUID id) {
        Transaction transaction = loadEditable(id);
        Attachment receipt = transaction.getReceipt();
        repository.delete(transaction);
        if (receipt != null) {
            attachmentService.delete(receipt);
        }
    }

    @Transactional
    public TransactionResponse attachReceipt(UUID id, MultipartFile file) {
        Transaction transaction = load(id);
        Attachment previous = transaction.getReceipt();
        transaction.setReceipt(attachmentService.upload(file));
        Transaction saved = repository.save(transaction);
        if (previous != null) {
            attachmentService.delete(previous);
        }
        return mapper.toResponse(saved);
    }

    @Transactional
    public void removeReceipt(UUID id) {
        Transaction transaction = load(id);
        Attachment receipt = transaction.getReceipt();
        if (receipt == null) {
            throw new AttachmentNotFoundException(AttachmentService.NOT_FOUND);
        }
        transaction.setReceipt(null);
        repository.save(transaction);
        attachmentService.delete(receipt);
    }

    @Transactional(readOnly = true)
    public TransactionPageResponse list(String from, String to, TransactionType type, String q, int page, int size) {
        List<Specification<Transaction>> filters = new ArrayList<>();
        MonthRange range = MonthRange.parseOptional(from, to, clock);
        if (range != null) {
            filters.add(TransactionSpecifications.dateBetween(range.startDate(), range.endDate()));
        }
        if (type != null) {
            filters.add(TransactionSpecifications.hasType(type));
        }
        SearchQuery search = SearchQuery.parse(q);
        if (search != null) {
            filters.add(TransactionSpecifications.matches(search.searchKey(), search.amountCents()));
        }

        Page<Transaction> result = repository.findAll(Specification.allOf(filters), PageRequest.of(page, size, ORDER));
        return new TransactionPageResponse(
                result.getContent().stream().map(mapper::toResponse).toList(),
                page,
                size,
                result.getTotalElements(),
                result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public TransactionSummaryResponse summary(String from, String to) {
        MonthRange range = MonthRange.parse(from, to, clock);
        long openingBalanceCents = cashSettingsService.getOpeningBalanceCents();
        long periodOpeningCents = openingBalanceCents + repository.sumBalanceBefore(range.startDate());
        long currentBalanceCents = openingBalanceCents + repository.sumBalance();
        List<MonthlyTotals> monthlyTotals = repository.sumByMonth(range.startDate(), range.endDate());
        List<DailyTotals> dailyTotals = range.isSingleMonth()
                ? repository.sumByDay(range.startDate(), range.endDate())
                : List.of();
        return TransactionSummaryCalculator.calculate(range, periodOpeningCents, currentBalanceCents, monthlyTotals, dailyTotals);
    }

    private Transaction load(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new TransactionNotFoundException("Lançamento não encontrado"));
    }

    private Transaction loadEditable(UUID id) {
        Transaction transaction = load(id);
        if (!transaction.isManual()) {
            throw new TransactionNotEditableException("Este lançamento foi gerado pela Cantina. Altere pela tela Cantina.");
        }
        return transaction;
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }
}
