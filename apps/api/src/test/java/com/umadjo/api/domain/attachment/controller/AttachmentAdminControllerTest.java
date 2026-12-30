package com.umadjo.api.domain.attachment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.umadjo.api.domain.attachment.backup.BackupZipVerifier;
import com.umadjo.api.domain.attachment.dto.AttachmentUsageResponse;
import com.umadjo.api.domain.attachment.dto.CleanupHistoryResponse;
import com.umadjo.api.domain.attachment.dto.CleanupPreviewResponse;
import com.umadjo.api.domain.attachment.dto.CleanupRequest;
import com.umadjo.api.domain.attachment.dto.CleanupResponse;
import com.umadjo.api.domain.attachment.dto.GeneratedBackup;
import com.umadjo.api.domain.attachment.service.AttachmentAdminService;
import com.umadjo.api.domain.attachment.service.AttachmentBackupService;
import com.umadjo.api.domain.attachment.service.AttachmentCleanupService;
import com.umadjo.api.domain.attachment.service.CleanupConfirmation;
import com.umadjo.api.domain.attachment.service.CleanupMonth;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.entity.UserRole;
import com.umadjo.api.domain.user.repository.UserRepository;
import com.umadjo.api.infra.authentication.config.SecurityConfig;
import com.umadjo.api.infra.authentication.config.SecurityErrorHandler;
import com.umadjo.api.infra.authentication.service.TokenService;
import com.umadjo.api.infra.exception.exceptions.BackupFailedException;
import com.umadjo.api.infra.exception.exceptions.BackupNotFoundException;
import com.umadjo.api.infra.exception.exceptions.BackupNotUsableException;
import com.umadjo.api.infra.exception.exceptions.InvalidFieldException;

@WebMvcTest(AttachmentAdminController.class)
@Import({ SecurityConfig.class, SecurityErrorHandler.class })
@TestPropertySource(properties = "api.security.cors.origins=http://localhost:5173")
class AttachmentAdminControllerTest {

    private static final byte[] ZIP = "PK\u0003\u0004 conteudo do zip".getBytes(StandardCharsets.ISO_8859_1);
    private static final String FILE_NAME = "backup-caixa-umadjo-anexos-ate-2026-05.zip";
    private static final String SHA = "ab".repeat(32);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AttachmentAdminService adminService;
    @MockitoBean
    private AttachmentBackupService backupService;
    @MockitoBean
    private AttachmentCleanupService cleanupService;
    @MockitoBean
    private TokenService tokenService;
    @MockitoBean
    private UserRepository userRepository;

    @TempDir
    Path tempDir;

    private static MockHttpServletRequestBuilder asAdmin(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer token-admin");
    }

    private static MockHttpServletRequestBuilder asCommon(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer token-comum");
    }

    private void user(String token, String email, String name, UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(email);
        user.setName(name);
        user.setRole(role);
        user.setActive(true);
        when(tokenService.validateToken(token)).thenReturn(email);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
    }

    @BeforeEach
    void setUp() {
        user("token-admin", "admin@email.com", "Admin da Silva", UserRole.ADMIN);
        user("token-comum", "comum@email.com", "Comum", UserRole.COMMON);
    }

    private GeneratedBackup generated() throws Exception {
        Path file = Files.write(tempDir.resolve("caixa-backup-teste.zip"), ZIP);
        return new GeneratedBackup(UUID.fromString("5b2f3c1d-0000-4000-8000-000000000001"), FILE_NAME, file, ZIP.length, SHA, 12, 58);
    }

    @Test
    @DisplayName("POST /backups: 200 application/zip com o ZIP no corpo, Content-Length, Content-Disposition e X-Backup-*; apaga o temporário")
    void backup() throws Exception {
        GeneratedBackup backup = generated();
        when(backupService.create("2026-05", "Admin da Silva")).thenReturn(backup);

        mvc.perform(asAdmin(post("/admin/attachments/backups")).contentType(MediaType.APPLICATION_JSON).content("{\"until\":\"2026-05\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andExpect(header().longValue("Content-Length", ZIP.length))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"" + FILE_NAME + "\""))
                .andExpect(header().string("X-Backup-Id", "5b2f3c1d-0000-4000-8000-000000000001"))
                .andExpect(header().string("X-Backup-Sha256", SHA))
                .andExpect(header().string("X-Backup-Attachment-Count", "12"))
                .andExpect(header().string("X-Backup-Transaction-Count", "58"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().bytes(ZIP));

        assertThat(backup.file()).doesNotExist();
    }

    @Test
    @DisplayName("POST /backups: os cabeçalhos do backup ficam expostos ao front de outra origem (CORS)")
    void backupCorsHeaders() throws Exception {
        when(backupService.create("2026-05", "Admin da Silva")).thenReturn(generated());

        mvc.perform(asAdmin(post("/admin/attachments/backups")).header("Origin", "http://localhost:5173")
                .contentType(MediaType.APPLICATION_JSON).content("{\"until\":\"2026-05\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(result -> assertThat(result.getResponse().getHeader("Access-Control-Expose-Headers"))
                        .contains("Content-Disposition", "Content-Length", "X-Backup-Id", "X-Backup-Sha256",
                                "X-Backup-Attachment-Count", "X-Backup-Transaction-Count"));

        mvc.perform(options("/admin/attachments/backups").header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /backups com erro de until: 400 em until no formato de validação")
    void backupInvalidUntil() throws Exception {
        when(backupService.create("2026-12", "Admin da Silva")).thenThrow(new InvalidFieldException(CleanupMonth.FIELD, CleanupMonth.NOT_PAST));
        when(backupService.create("2026-01", "Admin da Silva"))
                .thenThrow(new InvalidFieldException(CleanupMonth.FIELD, CleanupMonth.NOTHING_TO_CLEAN));

        mvc.perform(asAdmin(post("/admin/attachments/backups")).contentType(MediaType.APPLICATION_JSON).content("{\"until\":\"2026-12\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dados inválidos"))
                .andExpect(jsonPath("$.details[0].field").value("until"))
                .andExpect(jsonPath("$.details[0].message").value("Escolha até o mês passado. Os comprovantes do mês atual não podem ser limpos."));
        mvc.perform(asAdmin(post("/admin/attachments/backups")).contentType(MediaType.APPLICATION_JSON).content("{\"until\":\"2026-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].message").value("Não há anexos até esse mês."));
        mvc.perform(asAdmin(post("/admin/attachments/backups")).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Corpo da requisição inválido"));
    }

    @Test
    @DisplayName("POST /backups que falha na geração ou na conferência: 500 com a mensagem do backup, em JSON")
    void backupFailed() throws Exception {
        when(backupService.create(anyString(), anyString())).thenThrow(new BackupFailedException(BackupZipVerifier.VERIFICATION_FAILED));

        mvc.perform(asAdmin(post("/admin/attachments/backups")).contentType(MediaType.APPLICATION_JSON).content("{\"until\":\"2026-05\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(header().string("Content-Type", "application/json"))
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value(BackupZipVerifier.VERIFICATION_FAILED));
    }

    @Test
    @DisplayName("GET /usage e GET /cleanup-preview: 200 com os números do service")
    void usageAndPreview() throws Exception {
        when(adminService.usage()).thenReturn(new AttachmentUsageResponse(0, 10_737_418_240L, 0));
        when(adminService.preview("2026-05")).thenReturn(new CleanupPreviewResponse("2026-05", 12, 3_355_443, "2025-12", "2026-05", 58));
        when(adminService.preview(null)).thenThrow(new InvalidFieldException(CleanupMonth.FIELD, CleanupMonth.INVALID));

        mvc.perform(asAdmin(get("/admin/attachments/usage")))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"usedBytes\":0,\"quotaBytes\":10737418240,\"count\":0}"));
        mvc.perform(asAdmin(get("/admin/attachments/cleanup-preview").param("until", "2026-05")))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"until\":\"2026-05\",\"count\":12,\"bytes\":3355443,\"firstMonth\":\"2025-12\","
                        + "\"lastMonth\":\"2026-05\",\"transactionCount\":58}"));
        mvc.perform(asAdmin(get("/admin/attachments/cleanup-preview")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("until"))
                .andExpect(jsonPath("$.details[0].message").value("Informe o mês no formato AAAA-MM."));
    }

    @Test
    @DisplayName("POST /cleanups: 200 com count, bytesFreed e backupFileName; 400, 404 e 409 no formato da API")
    void cleanups() throws Exception {
        UUID id = UUID.randomUUID();
        String body = "{\"backupId\":\"" + id + "\",\"confirmation\":\"limpar anexos\"}";
        when(cleanupService.cleanup(new CleanupRequest(id, "limpar anexos"), "Admin da Silva"))
                .thenReturn(new CleanupResponse(12, 3_355_443, FILE_NAME))
                .thenThrow(new BackupNotUsableException("Backup expirado ou já usado. Gere outro."));
        when(cleanupService.cleanup(eq(new CleanupRequest(id, "errado")), anyString()))
                .thenThrow(new InvalidFieldException(CleanupConfirmation.FIELD, CleanupConfirmation.MISMATCH));
        UUID unknown = UUID.randomUUID();
        when(cleanupService.cleanup(eq(new CleanupRequest(unknown, "limpar anexos")), anyString()))
                .thenThrow(new BackupNotFoundException("Backup não encontrado"));

        mvc.perform(asAdmin(post("/admin/attachments/cleanups")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"count\":12,\"bytesFreed\":3355443,\"backupFileName\":\"" + FILE_NAME + "\"}"));
        mvc.perform(asAdmin(post("/admin/attachments/cleanups")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Backup expirado ou já usado. Gere outro."));
        mvc.perform(asAdmin(post("/admin/attachments/cleanups")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"backupId\":\"" + id + "\",\"confirmation\":\"errado\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("confirmation"))
                .andExpect(jsonPath("$.details[0].message").value("Digite LIMPAR ANEXOS para confirmar."));
        mvc.perform(asAdmin(post("/admin/attachments/cleanups")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"backupId\":\"" + unknown + "\",\"confirmation\":\"limpar anexos\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Backup não encontrado"));
        mvc.perform(asAdmin(post("/admin/attachments/cleanups")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"backupId\":\"nao-e-uuid\",\"confirmation\":\"limpar anexos\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Corpo da requisição inválido"));
    }

    @Test
    @DisplayName("GET /cleanups: histórico com createdAt, nome, contagem, meses, bytes e ZIP")
    void history() throws Exception {
        UUID id = UUID.randomUUID();
        when(cleanupService.history()).thenReturn(List.of(new CleanupHistoryResponse(id, Instant.parse("2026-12-03T13:00:00Z"),
                "Caio", 12, "2026-05", "2025-12", 3_355_443, FILE_NAME)));

        mvc.perform(asAdmin(get("/admin/attachments/cleanups")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].createdAt").value("2026-12-03T13:00:00Z"))
                .andExpect(jsonPath("$[0].performedByName").value("Caio"))
                .andExpect(jsonPath("$[0].attachmentCount").value(12))
                .andExpect(jsonPath("$[0].untilMonth").value("2026-05"))
                .andExpect(jsonPath("$[0].firstMonth").value("2025-12"))
                .andExpect(jsonPath("$[0].bytesFreed").value(3_355_443))
                .andExpect(jsonPath("$[0].backupFileName").value(FILE_NAME));
    }

    @Test
    @DisplayName("COMMON: 403 em todas as rotas; sem token: 401; nenhum service é chamado")
    void onlyAdmin() throws Exception {
        String cleanup = "{\"backupId\":\"" + UUID.randomUUID() + "\",\"confirmation\":\"LIMPAR ANEXOS\"}";
        List<MockHttpServletRequestBuilder> requests = List.of(
                get("/admin/attachments/usage"),
                get("/admin/attachments/cleanup-preview").param("until", "2026-05"),
                post("/admin/attachments/backups").contentType(MediaType.APPLICATION_JSON).content("{\"until\":\"2026-05\"}"),
                post("/admin/attachments/cleanups").contentType(MediaType.APPLICATION_JSON).content(cleanup),
                get("/admin/attachments/cleanups"));
        for (MockHttpServletRequestBuilder request : requests) {
            mvc.perform(asCommon(request)).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        }
        mvc.perform(get("/admin/attachments/usage")).andExpect(status().isUnauthorized());
        mvc.perform(post("/admin/attachments/backups").contentType(MediaType.APPLICATION_JSON).content("{\"until\":\"2026-05\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(adminService, backupService, cleanupService);
    }

    @Test
    @DisplayName("POST /cleanups usa o nome do usuário do token")
    void cleanupUsesTokenUser() throws Exception {
        when(cleanupService.cleanup(any(), eq("Admin da Silva"))).thenReturn(new CleanupResponse(0, 0, FILE_NAME));

        mvc.perform(asAdmin(post("/admin/attachments/cleanups")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"backupId\":\"" + UUID.randomUUID() + "\",\"confirmation\":\"LIMPAR ANEXOS\",\"performedByName\":\"Outro\"}"))
                .andExpect(status().isOk());
    }
}
