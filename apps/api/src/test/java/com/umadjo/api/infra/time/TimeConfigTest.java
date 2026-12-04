package com.umadjo.api.infra.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TimeConfigTest {

    @Test
    @DisplayName("o Clock da aplicação usa o fuso America/Sao_Paulo")
    void clockUsesSaoPauloZone() {
        assertThat(new TimeConfig().clock().getZone()).isEqualTo(ZoneId.of("America/Sao_Paulo"));
    }
}
