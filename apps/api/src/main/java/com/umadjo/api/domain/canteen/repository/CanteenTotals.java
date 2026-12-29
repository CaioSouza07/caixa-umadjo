package com.umadjo.api.domain.canteen.repository;

import java.time.LocalDate;
import java.util.UUID;

public interface CanteenTotals {

    UUID getId();

    String getName();

    LocalDate getDate();

    long getReceivedCents();

    long getOpenFiadosCents();

    long getOpenCount();

    long getResolvedCount();
}
