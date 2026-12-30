package com.umadjo.api.domain.attachment.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.umadjo.api.domain.attachment.dto.AttachmentUsageResponse;
import com.umadjo.api.domain.attachment.dto.CleanupPreviewResponse;
import com.umadjo.api.domain.attachment.repository.AttachmentRepository;
import com.umadjo.api.domain.attachment.repository.CleanupCandidates;
import com.umadjo.api.domain.attachment.repository.StoredAttachmentsTotals;
import com.umadjo.api.domain.transaction.repository.TransactionRepository;
import com.umadjo.api.infra.storage.StorageProperties;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AttachmentAdminService {

    private final AttachmentRepository attachmentRepository;
    private final TransactionRepository transactionRepository;
    private final StorageProperties storageProperties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public AttachmentUsageResponse usage() {
        StoredAttachmentsTotals totals = attachmentRepository.sumStored();
        return new AttachmentUsageResponse(totals.getBytes(), storageProperties.quotaBytes(), totals.getCount());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CleanupPreviewResponse preview(String until) {
        YearMonth month = CleanupMonth.parseUntil(until, clock);
        LocalDate end = month.atEndOfMonth();
        CleanupCandidates candidates = attachmentRepository.findCleanupCandidates(end);
        if (candidates.getCount() == 0) {
            return new CleanupPreviewResponse(month.toString(), 0, 0, null, null, 0);
        }
        YearMonth first = YearMonth.parse(candidates.getFirstMonth());
        long transactionCount = transactionRepository.countByDateBetween(first.atDay(1), end);
        return new CleanupPreviewResponse(month.toString(), candidates.getCount(), candidates.getBytes(),
                candidates.getFirstMonth(), candidates.getLastMonth(), transactionCount);
    }
}
