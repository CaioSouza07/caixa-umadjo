package com.umadjo.api.domain.canteen.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.umadjo.api.domain.canteen.entity.Canteen;
import com.umadjo.api.domain.canteen.entity.Debtor;
import com.umadjo.api.domain.canteen.entity.Fiado;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;
import com.umadjo.api.domain.canteen.mapper.CanteenText;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;

final class CanteenFixtures {

    static final Instant CREATED = Instant.parse("2026-11-16T22:00:00Z");

    private CanteenFixtures() {
    }

    static Canteen canteen(String name, LocalDate date, long receivedCents) {
        return new Canteen(UUID.randomUUID(), name, date, receivedCents, null, CREATED);
    }

    static Canteen canteen(UUID id, String name, LocalDate date) {
        return new Canteen(id, name, date, 0L, null, CREATED);
    }

    static Debtor debtor(String name) {
        return new Debtor(UUID.randomUUID(), name, CanteenText.key(name), CREATED);
    }

    static Fiado fiado(Canteen canteen, Debtor debtor, long amountCents) {
        return new Fiado(UUID.randomUUID(), canteen, debtor, "Itens da cantina", amountCents, FiadoStatus.OPEN, null, null, CREATED);
    }

    static Fiado resolved(Canteen canteen, Debtor debtor, long amountCents, FiadoStatus status, Instant resolvedAt) {
        return new Fiado(UUID.randomUUID(), canteen, debtor, "Itens da cantina", amountCents, status, resolvedAt, null, CREATED);
    }

    static Transaction transaction(TransactionType type, TransactionOrigin origin, long amountCents) {
        return new Transaction(UUID.randomUUID(), LocalDate.of(2026, 11, 20), "gerado", "gerado", type, origin, amountCents,
                CREATED, CREATED, null);
    }
}
