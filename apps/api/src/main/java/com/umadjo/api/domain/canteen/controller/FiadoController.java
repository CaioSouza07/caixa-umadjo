package com.umadjo.api.domain.canteen.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.umadjo.api.domain.canteen.dto.ForgiveResponse;
import com.umadjo.api.domain.canteen.dto.ReceiveResponse;
import com.umadjo.api.domain.canteen.service.FiadoService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/fiados")
@RequiredArgsConstructor
public class FiadoController {

    private final FiadoService service;

    @PostMapping("/{id}/receive")
    public ResponseEntity<ReceiveResponse> receive(@PathVariable UUID id) {
        return ResponseEntity.ok(service.receive(id));
    }

    @PostMapping("/{id}/forgive")
    public ResponseEntity<ForgiveResponse> forgive(@PathVariable UUID id) {
        return ResponseEntity.ok(service.forgive(id));
    }
}
