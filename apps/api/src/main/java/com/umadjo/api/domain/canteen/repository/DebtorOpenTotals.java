package com.umadjo.api.domain.canteen.repository;

import java.util.UUID;

public interface DebtorOpenTotals {

    UUID getId();

    String getName();

    long getOpenCents();

    long getOpenCount();

    long getCanteenCount();
}
