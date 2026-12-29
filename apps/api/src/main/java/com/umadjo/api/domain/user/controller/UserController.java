package com.umadjo.api.domain.user.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.umadjo.api.domain.user.dto.ChangePasswordRequest;
import com.umadjo.api.domain.user.dto.UpdateProfileRequest;
import com.umadjo.api.domain.user.dto.UserResponse;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/users/me")
@RequiredArgsConstructor
public class UserController {

    private final UserService service;

    @GetMapping
    public ResponseEntity<UserResponse> get(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getCurrent(user.getId()));
    }

    @PatchMapping
    public ResponseEntity<UserResponse> update(@AuthenticationPrincipal User user, @RequestBody @Valid UpdateProfileRequest data) {
        return ResponseEntity.ok(service.updateProfile(user.getId(), data));
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal User user, @RequestBody @Valid ChangePasswordRequest data) {
        service.changePassword(user.getId(), data);
        return ResponseEntity.noContent().build();
    }
}
