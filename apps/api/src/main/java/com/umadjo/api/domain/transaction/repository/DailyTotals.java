package com.umadjo.api.domain.transaction.repository;

public interface DailyTotals {

    int getDay();

    long getInCents();

    long getOutCents();
}
