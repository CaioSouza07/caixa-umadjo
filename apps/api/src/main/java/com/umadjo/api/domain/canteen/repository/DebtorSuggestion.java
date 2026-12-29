package com.umadjo.api.domain.canteen.repository;

import java.util.UUID;

public interface DebtorSuggestion {

    UUID getId();

    String getName();

    long getOpenCents();
}
