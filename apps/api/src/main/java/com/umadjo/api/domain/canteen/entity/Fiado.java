package com.umadjo.api.domain.canteen.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "fiados")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Fiado {

    public static final int DESCRIPTION_MAX_LENGTH = 80;
    public static final String DEFAULT_DESCRIPTION = "Itens da cantina";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "canteen_id", nullable = false, updatable = false)
    private Canteen canteen;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "debtor_id", nullable = false, updatable = false)
    private Debtor debtor;

    @Column(nullable = false, length = DESCRIPTION_MAX_LENGTH)
    private String description;

    @Column(nullable = false)
    private long amountCents;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private FiadoStatus status;

    private Instant resolvedAt;

    @Column(name = "payment_transaction_id")
    private UUID paymentTransactionId;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public boolean isOpen() {
        return status == FiadoStatus.OPEN;
    }

    public void pay(UUID transactionId, Instant when) {
        requireOpen();
        status = FiadoStatus.PAID;
        resolvedAt = when;
        paymentTransactionId = transactionId;
    }

    public void forgive(Instant when) {
        requireOpen();
        status = FiadoStatus.FORGIVEN;
        resolvedAt = when;
    }

    private void requireOpen() {
        if (!isOpen()) {
            throw new IllegalStateException("Fiado " + id + " já está " + status);
        }
    }
}
