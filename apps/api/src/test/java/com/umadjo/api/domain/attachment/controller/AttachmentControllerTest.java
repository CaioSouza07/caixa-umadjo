package com.umadjo.api.domain.attachment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.umadjo.api.domain.attachment.dto.AttachmentContent;
import com.umadjo.api.domain.attachment.service.AttachmentService;
import com.umadjo.api.domain.user.entity.User;
import com.umadjo.api.domain.user.entity.UserRole;
import com.umadjo.api.domain.user.repository.UserRepository;
import com.umadjo.api.infra.authentication.config.SecurityConfig;
import com.umadjo.api.infra.authentication.config.SecurityErrorHandler;
import com.umadjo.api.infra.authentication.service.TokenService;
import com.umadjo.api.infra.exception.exceptions.AttachmentArchivedException;
import com.umadjo.api.infra.exception.exceptions.AttachmentNotFoundException;
import com.umadjo.api.infra.exception.exceptions.StorageException;
import com.umadjo.api.infra.exception.exceptions.StorageObjectNotFoundException;

@WebMvcTest(AttachmentController.class)
@Import({ SecurityConfig.class, SecurityErrorHandler.class })
@TestPropertySource(properties = "api.security.cors.origins=http://localhost:5173")
class AttachmentControllerTest {

    private static final byte[] PDF = "%PDF-1.7 comprovante".getBytes(StandardCharsets.UTF_8);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AttachmentService service;
    @MockitoBean
    private TokenService tokenService;
    @MockitoBean
    private UserRepository userRepository;

    private static MockHttpServletRequestBuilder asCommon(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer token-comum");
    }

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("comum@teste.com");
        user.setRole(UserRole.COMMON);
        user.setActive(true);
        when(tokenService.validateToken("token-comum")).thenReturn("comum@teste.com");
        when(userRepository.findByEmail("comum@teste.com")).thenReturn(Optional.of(user));
    }

    private static final class TrackingStream extends ByteArrayInputStream {
        private boolean closed;

        TrackingStream(byte[] content) {
            super(content);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }

    @Test
    @DisplayName("download: 200 com o arquivo, Content-Type, Content-Length e Content-Disposition inline, fechando o stream")
    void inline() throws Exception {
        UUID id = UUID.randomUUID();
        var stream = new TrackingStream(PDF);
        when(service.open(id)).thenReturn(new AttachmentContent("nota.pdf", "application/pdf", PDF.length, stream));

        mvc.perform(asCommon(get("/attachments/" + id + "/content")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().longValue("Content-Length", PDF.length))
                .andExpect(header().string("Content-Disposition", "inline; filename*=UTF-8''nota.pdf"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(PDF));
        assertThat(stream.closed).isTrue();
    }

    @Test
    @DisplayName("download com ?download=true: Content-Disposition attachment, com nome acentuado codificado em UTF-8")
    void attachment() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.open(id)).thenReturn(new AttachmentContent("recibo de março (1).jpg", "image/jpeg", PDF.length,
                new ByteArrayInputStream(PDF)));

        mvc.perform(asCommon(get("/attachments/" + id + "/content").param("download", "true")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/jpeg"))
                .andExpect(header().string("Content-Disposition", "attachment; filename*=UTF-8''recibo%20de%20mar%C3%A7o%20%281%29.jpg"));
    }

    @Test
    @DisplayName("Content-Disposition escapa aspas, ponto e vírgula e barra invertida do nome")
    void contentDispositionEscapes() {
        assertThat(AttachmentController.contentDisposition(false, "a\";b\\c*.pdf"))
                .isEqualTo("inline; filename*=UTF-8''a%22%3Bb%5Cc%2A.pdf");
    }

    @Test
    @DisplayName("anexo inexistente: 404 'Comprovante não encontrado'")
    void notFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.open(id)).thenThrow(new AttachmentNotFoundException("Comprovante não encontrado"));

        mvc.perform(asCommon(get("/attachments/" + id + "/content")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("Comprovante não encontrado"));
    }

    @Test
    @DisplayName("linha existe, mas o arquivo sumiu do storage: 404 'Arquivo do comprovante não encontrado.'")
    void missingFile() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.open(id)).thenThrow(new StorageObjectNotFoundException("2026/11/sumiu.pdf"));

        mvc.perform(asCommon(get("/attachments/" + id + "/content")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Arquivo do comprovante não encontrado."))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    @DisplayName("comprovante arquivado: 410 com o nome do backup")
    void archived() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.open(id)).thenThrow(new AttachmentArchivedException("Comprovante arquivado no backup backup-2026-11.zip."));

        mvc.perform(asCommon(get("/attachments/" + id + "/content")))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value(410))
                .andExpect(jsonPath("$.message").value("Comprovante arquivado no backup backup-2026-11.zip."));
    }

    @Test
    @DisplayName("falha do storage: 500 genérico")
    void storageFailure() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.open(id)).thenThrow(new StorageException("Falha no storage S3 ao abrir o arquivo x no bucket y"));

        mvc.perform(asCommon(get("/attachments/" + id + "/content")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Erro interno no servidor"));
    }

    @Test
    @DisplayName("id que não é UUID: 400; sem token: 401 sem chamar o service")
    void invalidIdAndWithoutToken() throws Exception {
        mvc.perform(asCommon(get("/attachments/abc/content")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("id"));
        mvc.perform(get("/attachments/" + UUID.randomUUID() + "/content"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(service);
    }
}
