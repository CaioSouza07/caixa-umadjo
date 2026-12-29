package com.umadjo.api.domain.user.service;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.umadjo.api.domain.user.dto.ChangePasswordRequest;
import com.umadjo.api.domain.user.dto.CreateUserRequest;
import com.umadjo.api.domain.user.dto.LoginUserRequest;
import com.umadjo.api.domain.user.dto.UpdateProfileRequest;
import com.umadjo.api.domain.user.dto.UserResponse;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.mapper.UserMapper;
import com.umadjo.api.domain.user.repository.UserRepository;
import com.umadjo.api.infra.authentication.dto.AuthResponse;
import com.umadjo.api.infra.authentication.service.TokenService;
import com.umadjo.api.infra.exception.exceptions.InvalidPasswordException;
import com.umadjo.api.infra.exception.exceptions.UserAlreadyExistsException;
import com.umadjo.api.infra.validation.StrongPassword;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    static final String CURRENT_PASSWORD_FIELD = "currentPassword";
    static final String NEW_PASSWORD_FIELD = "newPassword";
    static final String WRONG_CURRENT_PASSWORD = "Senha atual incorreta.";
    static final String SAME_PASSWORD = "A nova senha precisa ser diferente da atual.";

    private final UserRepository repository;
    private final UserMapper mapper;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Transactional
    public UserResponse register(CreateUserRequest data) {
        if (repository.existsByEmail(mapper.normalizeEmail(data.email()))) {
            throw new UserAlreadyExistsException("E-mail informado já cadastrado");
        }

        try {
            User user = repository.saveAndFlush(mapper.toEntity(data, passwordEncoder.encode(data.password())));
            return mapper.toResponse(user);
        } catch (DataIntegrityViolationException ex) {
            throw new UserAlreadyExistsException("E-mail informado já cadastrado");
        }
    }

    public AuthResponse login(LoginUserRequest data) {
        var credentials = new UsernamePasswordAuthenticationToken(mapper.normalizeEmail(data.email()), data.password());
        var authentication = authenticationManager.authenticate(credentials);

        User user = (User) authentication.getPrincipal();
        return new AuthResponse(tokenService.generateToken(user), mapper.toResponse(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrent(UUID userId) {
        return mapper.toResponse(loadActive(userId));
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest data) {
        User user = loadActive(userId);
        user.setName(data.name());
        return mapper.toResponse(repository.save(user));
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest data) {
        User user = loadActive(userId);
        if (!currentPasswordMatches(data.currentPassword(), user.getPassword())) {
            throw new InvalidPasswordException(CURRENT_PASSWORD_FIELD, WRONG_CURRENT_PASSWORD);
        }
        if (data.newPassword().equals(data.currentPassword())) {
            throw new InvalidPasswordException(NEW_PASSWORD_FIELD, SAME_PASSWORD);
        }
        user.setPassword(passwordEncoder.encode(data.newPassword()));
        repository.save(user);
    }

    private boolean currentPasswordMatches(String rawPassword, String passwordHash) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > StrongPassword.MAX_BYTES) {
            return false;
        }
        return passwordEncoder.matches(rawPassword, passwordHash);
    }

    private User loadActive(UUID userId) {
        return repository.findById(userId)
                .filter(User::isEnabled)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Usuário do token não encontrado ou inativo"));
    }
}
