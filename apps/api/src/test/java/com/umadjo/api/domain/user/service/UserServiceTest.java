package com.umadjo.api.domain.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.umadjo.api.domain.user.dto.ChangePasswordRequest;
import com.umadjo.api.domain.user.dto.CreateUserRequest;
import com.umadjo.api.domain.user.dto.LoginUserRequest;
import com.umadjo.api.domain.user.dto.UpdateProfileRequest;
import com.umadjo.api.domain.user.dto.UserResponse;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.entity.UserRole;
import com.umadjo.api.domain.user.mapper.UserMapper;
import com.umadjo.api.domain.user.repository.UserRepository;
import com.umadjo.api.infra.authentication.dto.AuthResponse;
import com.umadjo.api.infra.authentication.service.TokenService;
import com.umadjo.api.infra.exception.exceptions.InvalidPasswordException;
import com.umadjo.api.infra.exception.exceptions.UserAlreadyExistsException;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository repository;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TokenService tokenService;

    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(repository, new UserMapper(), authenticationManager, passwordEncoder, tokenService);
    }

    private void saveReturnsEntityWithId() {
        when(repository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });
    }

    @Test
    @DisplayName("register: salva com senha em hash, e-mail normalizado e role COMMON por padrão")
    void registerSavesUserWithHashedPasswordAndDefaultRole() {
        var request = new CreateUserRequest("Fulano", "  Fulano@Teste.COM ", "senha123", null);
        when(repository.existsByEmail("fulano@teste.com")).thenReturn(false);
        when(passwordEncoder.encode("senha123")).thenReturn("hash-bcrypt");
        saveReturnsEntityWithId();

        UserResponse response = service.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).saveAndFlush(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getPassword()).isEqualTo("hash-bcrypt");
        assertThat(saved.getEmail()).isEqualTo("fulano@teste.com");
        assertThat(saved.getRole()).isEqualTo(UserRole.COMMON);
        assertThat(saved.isActive()).isTrue();

        assertThat(response.id()).isNotNull();
        assertThat(response.email()).isEqualTo("fulano@teste.com");
        assertThat(response.role()).isEqualTo(UserRole.COMMON);
    }

    @Test
    @DisplayName("register: respeita a role informada na requisição")
    void registerKeepsRequestedRole() {
        var request = new CreateUserRequest("Chefe", "chefe@teste.com", "senha123", UserRole.ADMIN);
        when(repository.existsByEmail("chefe@teste.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        saveReturnsEntityWithId();

        UserResponse response = service.register(request);

        assertThat(response.role()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    @DisplayName("register: e-mail já cadastrado lança UserAlreadyExistsException sem salvar")
    void registerRejectsExistingEmail() {
        var request = new CreateUserRequest("Fulano", "FULANO@teste.com", "senha123", null);
        when(repository.existsByEmail("fulano@teste.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(request))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasMessage("E-mail informado já cadastrado");

        verify(passwordEncoder, never()).encode(anyString());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("register: violação de UNIQUE no banco (cadastro simultâneo) vira UserAlreadyExistsException")
    void registerTranslatesUniqueViolationIntoConflict() {
        var request = new CreateUserRequest("Fulano", "fulano@teste.com", "senha123", null);
        when(repository.existsByEmail("fulano@teste.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(repository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key value violates unique constraint"));

        assertThatThrownBy(() -> service.register(request))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasMessage("E-mail informado já cadastrado");
    }

    @Test
    @DisplayName("login: autentica com e-mail normalizado e devolve token + usuário")
    void loginAuthenticatesWithNormalizedEmailAndReturnsToken() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Admin");
        user.setEmail("admin@teste.com");
        user.setRole(UserRole.ADMIN);
        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
        when(tokenService.generateToken(user)).thenReturn("jwt-gerado");

        AuthResponse response = service.login(new LoginUserRequest(" ADMIN@Teste.com ", "Admin@123"));

        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue().getPrincipal()).isEqualTo("admin@teste.com");
        assertThat(captor.getValue().getCredentials()).isEqualTo("Admin@123");

        assertThat(response.token()).isEqualTo("jwt-gerado");
        assertThat(response.user().email()).isEqualTo("admin@teste.com");
        assertThat(response.user().role()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    @DisplayName("login: credenciais inválidas propagam a exceção e não geram token")
    void loginPropagatesBadCredentials() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> service.login(new LoginUserRequest("admin@teste.com", "errada")))
                .isInstanceOf(BadCredentialsException.class);

        verify(tokenService, never()).generateToken(any());
    }

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private User storedUser() {
        User user = new User();
        user.setId(USER_ID);
        user.setName("admin");
        user.setEmail("admin@email.com");
        user.setPassword("hash-atual");
        user.setRole(UserRole.ADMIN);
        user.setActive(true);
        return user;
    }

    private User givenStoredUser() {
        User user = storedUser();
        when(repository.findById(USER_ID)).thenReturn(Optional.of(user));
        return user;
    }

    private void saveReturnsArgument() {
        when(repository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("getCurrent: devolve id, nome, e-mail e role do usuário do token")
    void getCurrentReturnsUser() {
        givenStoredUser();

        UserResponse response = service.getCurrent(USER_ID);

        assertThat(response).isEqualTo(new UserResponse(USER_ID, "admin", "admin@email.com", UserRole.ADMIN));
    }

    @Test
    @DisplayName("getCurrent: usuário do token apagado ou desativado depois do filtro vira falha de autenticação (401)")
    void getCurrentRejectsMissingOrDisabledUser() {
        when(repository.findById(USER_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getCurrent(USER_ID)).isInstanceOf(AuthenticationCredentialsNotFoundException.class);

        User disabled = storedUser();
        disabled.setActive(false);
        when(repository.findById(USER_ID)).thenReturn(Optional.of(disabled));
        assertThatThrownBy(() -> service.getCurrent(USER_ID)).isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    @DisplayName("updateProfile: grava o nome normalizado e mantém e-mail, role e senha")
    void updateProfileSavesNormalizedName() {
        givenStoredUser();
        saveReturnsArgument();

        UserResponse response = service.updateProfile(USER_ID, new UpdateProfileRequest("  Tesouraria   UMADJO "));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("Tesouraria UMADJO");
        assertThat(saved.getEmail()).isEqualTo("admin@email.com");
        assertThat(saved.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(saved.getPassword()).isEqualTo("hash-atual");
        assertThat(response).isEqualTo(new UserResponse(USER_ID, "Tesouraria UMADJO", "admin@email.com", UserRole.ADMIN));
    }

    @Test
    @DisplayName("updateProfile: usuário inexistente não salva nada")
    void updateProfileRejectsMissingUser() {
        when(repository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateProfile(USER_ID, new UpdateProfileRequest("Tesouraria")))
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("changePassword: grava o hash da nova senha")
    void changePasswordSavesNewHash() {
        givenStoredUser();
        when(passwordEncoder.matches("Admin@123", "hash-atual")).thenReturn(true);
        when(passwordEncoder.encode("caixa2026")).thenReturn("hash-novo");

        service.changePassword(USER_ID, new ChangePasswordRequest("Admin@123", "caixa2026"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("hash-novo");
        assertThat(captor.getValue().getEmail()).isEqualTo("admin@email.com");
    }

    @Test
    @DisplayName("changePassword: senha atual errada é 400 em currentPassword e não grava nada")
    void changePasswordRejectsWrongCurrent() {
        givenStoredUser();
        when(passwordEncoder.matches("errada", "hash-atual")).thenReturn(false);

        assertThatThrownBy(() -> service.changePassword(USER_ID, new ChangePasswordRequest("errada", "caixa2026")))
                .isInstanceOf(InvalidPasswordException.class)
                .hasMessage("Senha atual incorreta.")
                .extracting("field").isEqualTo("currentPassword");
        verify(passwordEncoder, never()).encode(anyString());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("changePassword: nova igual à atual é 400 em newPassword e não grava nada")
    void changePasswordRejectsSamePassword() {
        givenStoredUser();
        when(passwordEncoder.matches("caixa2026", "hash-atual")).thenReturn(true);

        assertThatThrownBy(() -> service.changePassword(USER_ID, new ChangePasswordRequest("caixa2026", "caixa2026")))
                .isInstanceOf(InvalidPasswordException.class)
                .hasMessage("A nova senha precisa ser diferente da atual.")
                .extracting("field").isEqualTo("newPassword");
        verify(passwordEncoder, never()).encode(anyString());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("changePassword: confere a senha atual antes de comparar com a nova")
    void changePasswordChecksCurrentBeforeSame() {
        givenStoredUser();
        when(passwordEncoder.matches("caixa2026", "hash-atual")).thenReturn(false);

        assertThatThrownBy(() -> service.changePassword(USER_ID, new ChangePasswordRequest("caixa2026", "caixa2026")))
                .isInstanceOf(InvalidPasswordException.class)
                .hasMessage("Senha atual incorreta.");
    }

    @Test
    @DisplayName("changePassword: senha atual com mais de 72 bytes é 'Senha atual incorreta.' sem chamar o BCrypt")
    void changePasswordRejectsCurrentOver72BytesWithoutBcrypt() {
        givenStoredUser();

        for (String tooLong : new String[] { "a".repeat(73), "ç".repeat(37) }) {
            assertThatThrownBy(() -> service.changePassword(USER_ID, new ChangePasswordRequest(tooLong, "caixa2026")))
                    .isInstanceOf(InvalidPasswordException.class)
                    .hasMessage("Senha atual incorreta.");
        }
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("changePassword com BCrypt de verdade: antiga fora da regra nova troca, 72 bytes confere e 73 bytes é 400")
    void changePasswordWithRealBcrypt() {
        PasswordEncoder bcrypt = new BCryptPasswordEncoder(4);
        UserService realService = new UserService(repository, new UserMapper(), authenticationManager, bcrypt, tokenService);
        String weakOld = "123456";
        User user = storedUser();
        user.setPassword(bcrypt.encode(weakOld));
        when(repository.findById(USER_ID)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> realService.changePassword(USER_ID, new ChangePasswordRequest("ç".repeat(37), "caixa2026")))
                .isInstanceOf(InvalidPasswordException.class)
                .hasMessage("Senha atual incorreta.");

        realService.changePassword(USER_ID, new ChangePasswordRequest(weakOld, "caixa2026"));
        assertThat(bcrypt.matches("caixa2026", user.getPassword())).isTrue();
        assertThat(bcrypt.matches(weakOld, user.getPassword())).isFalse();

        String max = "ç".repeat(35) + "a1";
        realService.changePassword(USER_ID, new ChangePasswordRequest("caixa2026", max));
        realService.changePassword(USER_ID, new ChangePasswordRequest(max, "caixa2027"));
        assertThat(bcrypt.matches("caixa2027", user.getPassword())).isTrue();
    }
}
