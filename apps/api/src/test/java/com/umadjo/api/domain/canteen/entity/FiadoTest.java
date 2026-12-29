package com.umadjo.api.domain.canteen.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FiadoTest {

    private static final Instant WHEN = Instant.parse("2026-11-20T15:00:00Z");

    private static Fiado open() {
        return new Fiado(UUID.randomUUID(), null, null, "Itens da cantina", 100L, FiadoStatus.OPEN, null, null, WHEN);
    }

    @Test
    @DisplayName("pay e forgive marcam o status, a hora e (no pagamento) o lançamento")
    void transitions() {
        UUID transactionId = UUID.randomUUID();
        Fiado paid = open();
        paid.pay(transactionId, WHEN);
        assertThat(paid.getStatus()).isEqualTo(FiadoStatus.PAID);
        assertThat(paid.getResolvedAt()).isEqualTo(WHEN);
        assertThat(paid.getPaymentTransactionId()).isEqualTo(transactionId);
        assertThat(paid.isOpen()).isFalse();

        Fiado forgiven = open();
        forgiven.forgive(WHEN);
        assertThat(forgiven.getStatus()).isEqualTo(FiadoStatus.FORGIVEN);
        assertThat(forgiven.getPaymentTransactionId()).isNull();
    }

    @Test
    @DisplayName("fiado já resolvido não muda de novo")
    void resolvedOnlyOnce() {
        Fiado fiado = open();
        fiado.forgive(WHEN);

        assertThatThrownBy(() -> fiado.pay(UUID.randomUUID(), WHEN)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> fiado.forgive(WHEN)).isInstanceOf(IllegalStateException.class);
        assertThat(fiado.getStatus()).isEqualTo(FiadoStatus.FORGIVEN);
    }
}
