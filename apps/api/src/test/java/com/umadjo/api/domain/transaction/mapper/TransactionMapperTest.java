package com.umadjo.api.domain.transaction.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
    @DisplayName("toResponse: devolve todos os campos, sem a chave de busca")
    void toResponse() {
        var id = UUID.randomUUID();
        var created = Instant.parse("2026-11-15T13:00:00Z");
        var updated = Instant.parse("2026-11-16T13:00:00Z");
        var transaction = new Transaction(id, LocalDate.of(2026, 11, 15), "Venda", "venda", TransactionType.CANTINA,
                TransactionOrigin.CANTINA, 1500L, created, updated);

        assertThat(mapper.toResponse(transaction)).isEqualTo(new TransactionResponse(id, LocalDate.of(2026, 11, 15), "Venda",
                TransactionType.CANTINA, TransactionOrigin.CANTINA, 1500L, created, updated));
    }
}
