package com.umadjo.api.domain.canteen.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.umadjo.api.domain.canteen.dto.DebtorDetailResponse;
import com.umadjo.api.domain.canteen.dto.DebtorListResponse;
import com.umadjo.api.domain.canteen.dto.DebtorSuggestionResponse;
import com.umadjo.api.domain.canteen.dto.ForgiveAllResponse;
import com.umadjo.api.domain.canteen.dto.ReceiveAllResponse;
import com.umadjo.api.domain.canteen.service.DebtorService;
import com.umadjo.api.domain.canteen.service.FiadoService;

import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/debtors")
@RequiredArgsConstructor
public class DebtorController {

    private final DebtorService service;
    private final FiadoService fiadoService;

    @GetMapping
    public ResponseEntity<DebtorListResponse> list(
            @RequestParam(defaultValue = "open") @Pattern(regexp = "open", message = "Valor inválido.") String status) {
        return ResponseEntity.ok(service.listOpen());
    }

    @GetMapping("/suggestions")
    public ResponseEntity<List<DebtorSuggestionResponse>> suggestions(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(service.suggestions(q));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DebtorDetailResponse> detail(@PathVariable UUID id) {
        return ResponseEntity.ok(service.detail(id));
    }

    @PostMapping("/{id}/receive-all")
    public ResponseEntity<ReceiveAllResponse> receiveAll(@PathVariable UUID id) {
        return ResponseEntity.ok(fiadoService.receiveAll(id));
    }

    @PostMapping("/{id}/forgive-all")
    public ResponseEntity<ForgiveAllResponse> forgiveAll(@PathVariable UUID id) {
        return ResponseEntity.ok(fiadoService.forgiveAll(id));
    }
}
