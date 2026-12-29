package com.umadjo.api.domain.canteen.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.umadjo.api.domain.canteen.dto.CanteenDetailResponse;
import com.umadjo.api.domain.canteen.dto.CanteenFiadoResponse;
import com.umadjo.api.domain.canteen.dto.CanteenListResponse;
import com.umadjo.api.domain.canteen.dto.CanteenRequest;
import com.umadjo.api.domain.canteen.dto.FiadoRequest;
import com.umadjo.api.domain.canteen.service.CanteenService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/canteens")
@RequiredArgsConstructor
public class CanteenController {

    private final CanteenService service;

    @PostMapping
    public ResponseEntity<CanteenDetailResponse> create(@RequestBody @Valid CanteenRequest data) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(data));
    }

    @GetMapping
    public ResponseEntity<CanteenListResponse> list(
            @RequestParam(required = false)
            @Min(value = 1, message = "Ano inválido.")
            @Max(value = 9999, message = "Ano inválido.") Integer year) {
        return ResponseEntity.ok(service.list(year));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CanteenDetailResponse> detail(@PathVariable UUID id) {
        return ResponseEntity.ok(service.detail(id));
    }

    @PostMapping("/{id}/fiados")
    public ResponseEntity<CanteenFiadoResponse> addFiado(@PathVariable UUID id, @RequestBody @Valid FiadoRequest data) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addFiado(id, data));
    }
}
