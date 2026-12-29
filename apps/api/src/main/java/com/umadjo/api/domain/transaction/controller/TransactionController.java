package com.umadjo.api.domain.transaction.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.umadjo.api.domain.transaction.dto.TransactionPageResponse;
import com.umadjo.api.domain.transaction.dto.TransactionRequest;
import com.umadjo.api.domain.transaction.dto.TransactionResponse;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.service.TransactionService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService service;

    @PostMapping
    public ResponseEntity<TransactionResponse> create(@RequestBody @Valid TransactionRequest data) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(data));
    }

    @GetMapping
    public ResponseEntity<TransactionPageResponse> list(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "A página deve ser maior ou igual a 0.") int page,
            @RequestParam(defaultValue = "50")
            @Min(value = 1, message = "O tamanho da página deve ficar entre 1 e 200.")
            @Max(value = 200, message = "O tamanho da página deve ficar entre 1 e 200.") int size) {
        return ResponseEntity.ok(service.list(from, to, type, q, page, size));
    }

    @GetMapping("/summary")
    public ResponseEntity<TransactionSummaryResponse> summary(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to) {
        return ResponseEntity.ok(service.summary(from, to));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionResponse> update(@PathVariable UUID id, @RequestBody @Valid TransactionRequest data) {
        return ResponseEntity.ok(service.update(id, data));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/receipt")
    public ResponseEntity<TransactionResponse> attachReceipt(@PathVariable UUID id,
            @RequestParam(name = "file", required = false) MultipartFile file) {
        return ResponseEntity.ok(service.attachReceipt(id, file));
    }

    @DeleteMapping("/{id}/receipt")
    public ResponseEntity<Void> removeReceipt(@PathVariable UUID id) {
        service.removeReceipt(id);
        return ResponseEntity.noContent().build();
    }
}
