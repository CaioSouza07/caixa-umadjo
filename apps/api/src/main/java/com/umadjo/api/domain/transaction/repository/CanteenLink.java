package com.umadjo.api.domain.transaction.repository;

import java.util.UUID;

public interface CanteenLink {

    UUID getTransactionId();

    UUID getCanteenId();
}
