package com.umadjo.api.domain.transaction.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.umadjo.api.domain.attachment.entity.Attachment;
import com.umadjo.api.domain.transaction.dto.ReceiptResponse;
import com.umadjo.api.domain.transaction.dto.TransactionRequest;
import com.umadjo.api.domain.transaction.dto.TransactionResponse;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;

class TransactionMapperTest {

    private final TransactionMapper mapper = new TransactionMapper();

    @Test
    @DisplayName("apply: copia os campos, normaliza a descrição e preenche a chave de busca")
    void apply() {
        var request = new TransactionRequest(LocalDate.of(2026, 11, 15), "  Oferta  do Culto ", "OUT", 35000L);
        var transaction = new Transaction();

        mapper.apply(request, transaction);

        assertThat(transaction.getDate()).isEqualTo(LocalDate.of(2026, 11, 15));
        assertThat(transaction.getDescription()).isEqualTo("Oferta do Culto");
        assertThat(transaction.getDescriptionSearch()).isEqualTo("oferta do culto");
        assertThat(transaction.getType()).isEqualTo(TransactionType.OUT);
        assertThat(transaction.getAmountCents()).isEqualTo(35000L);
        assertThat(transaction.getOrigin()).isEqualTo(TransactionOrigin.MANUAL);
    }

    @Test
    @DisplayName("toResponse: devolve todos os campos, sem a chave de busca, e receipt null sem comprovante")
    void toResponse() {
        var id = UUID.randomUUID();
        var created = Instant.parse("2026-11-15T13:00:00Z");
        var updated = Instant.parse("2026-11-16T13:00:00Z");
        var transaction = new Transaction(id, LocalDate.of(2026, 11, 15), "Venda", "venda", TransactionType.CANTINA,
                TransactionOrigin.CANTINA, 1500L, created, updated, null);

        assertThat(mapper.toResponse(transaction)).isEqualTo(new TransactionResponse(id, LocalDate.of(2026, 11, 15), "Venda",
                TransactionType.CANTINA, TransactionOrigin.CANTINA, 1500L, created, updated, null, null));
    }

    @Test
    @DisplayName("toResponse com canteenId: devolve a cantina ligada ao lançamento")
    void toResponseWithCanteenId() {
        var canteenId = UUID.randomUUID();
        var created = Instant.parse("2026-11-15T13:00:00Z");
        var transaction = new Transaction(UUID.randomUUID(), LocalDate.of(2026, 11, 15), "Cantina — Culto", "cantina — culto",
                TransactionType.CANTINA, TransactionOrigin.CANTINA, 1500L, created, created, null);

        assertThat(mapper.toResponse(transaction, canteenId).canteenId()).isEqualTo(canteenId);
        assertThat(mapper.toResponse(transaction).canteenId()).isNull();
    }

    @Test
    @DisplayName("toResponse: comprovante vira receipt com nome original, tipo, tamanho e archivedIn, sem a chave do storage")
    void toResponseWithReceipt() {
        var receiptId = UUID.randomUUID();
        var created = Instant.parse("2026-11-15T13:00:00Z");
        var receipt = new Attachment(receiptId, "2026/11/abc.pdf", "nota.pdf", "application/pdf", 183422L, null, created);
        var transaction = new Transaction(UUID.randomUUID(), LocalDate.of(2026, 11, 15), "Venda", "venda", TransactionType.IN,
                TransactionOrigin.MANUAL, 1500L, created, created, receipt);

        assertThat(mapper.toResponse(transaction).receipt())
                .isEqualTo(new ReceiptResponse(receiptId, "nota.pdf", "application/pdf", 183422L, null));

        receipt.setStorageKey(null);
        receipt.setArchivedIn("backup-2026-11.zip");
        assertThat(mapper.toResponse(transaction).receipt().archivedIn()).isEqualTo("backup-2026-11.zip");
    }
}
