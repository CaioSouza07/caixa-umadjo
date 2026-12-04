package com.umadjo.api.domain.settings.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.umadjo.api.domain.settings.dto.CashSettingsResponse;
import com.umadjo.api.domain.settings.dto.UpdateCashSettingsRequest;
import com.umadjo.api.domain.settings.service.CashSettingsService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/settings/cash")
@RequiredArgsConstructor
public class CashSettingsController {

    private final CashSettingsService service;

    @GetMapping
    public ResponseEntity<CashSettingsResponse> get() {
        return ResponseEntity.ok(service.get());
    }

    @PutMapping
    public ResponseEntity<CashSettingsResponse> update(@RequestBody @Valid UpdateCashSettingsRequest data) {
        return ResponseEntity.ok(service.update(data));
    }
}
