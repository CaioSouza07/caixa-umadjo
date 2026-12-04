package com.umadjo.api.domain.transaction.repository;

public interface MonthlyTotals {

    int getYear();

    int getMonth();

    long getInCents();

    long getOutCents();

    long getCantinaCents();

    long getCount();
}
