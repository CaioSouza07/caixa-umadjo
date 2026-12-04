package com.umadjo.api.domain.settings.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.umadjo.api.domain.settings.entity.CashSettings;

public interface CashSettingsRepository extends JpaRepository<CashSettings, Short> {
}
