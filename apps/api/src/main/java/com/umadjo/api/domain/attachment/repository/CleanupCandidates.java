package com.umadjo.api.domain.attachment.repository;

public interface CleanupCandidates {

    long getCount();

    long getBytes();

    String getFirstMonth();

    String getLastMonth();
}
