package com.umadjo.api.domain.transaction.mapper;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.umadjo.api.domain.attachment.entity.Attachment;
import com.umadjo.api.domain.transaction.dto.ReceiptResponse;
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
        return toResponse(transaction, null);
    }

    public TransactionResponse toResponse(Transaction transaction, UUID canteenId) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getDate(),
                transaction.getDescription(),
                transaction.getType(),
                transaction.getOrigin(),
                transaction.getAmountCents(),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt(),
                toReceiptResponse(transaction.getReceipt()),
                canteenId);
    }

    public ReceiptResponse toReceiptResponse(Attachment receipt) {
        if (receipt == null) {
            return null;
        }
        return new ReceiptResponse(receipt.getId(), receipt.getOriginalName(), receipt.getContentType(),
                receipt.getSizeBytes(), receipt.getArchivedIn());
    }
}
