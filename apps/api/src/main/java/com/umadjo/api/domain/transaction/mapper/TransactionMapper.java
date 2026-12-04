package com.umadjo.api.domain.transaction.mapper;

import org.springframework.stereotype.Component;

import com.umadjo.api.domain.transaction.dto.TransactionRequest;
import com.umadjo.api.domain.transaction.dto.TransactionResponse;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionType;

@Component
public class TransactionMapper {

    public void apply(TransactionRequest request, Transaction transaction) {
        String description = DescriptionNormalizer.normalize(request.description());
        transaction.setDate(request.date());
        transaction.setDescription(description);
        transaction.setDescriptionSearch(DescriptionNormalizer.toSearchKey(description));
        transaction.setType(TransactionType.valueOf(request.type()));
        transaction.setAmountCents(request.amountCents());
    }

    public TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getDate(),
                transaction.getDescription(),
                transaction.getType(),
                transaction.getOrigin(),
                transaction.getAmountCents(),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt());
    }
}
