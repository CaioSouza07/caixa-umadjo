package com.umadjo.api.domain.attachment.service;

import static com.umadjo.api.domain.attachment.repository.AttachmentTotalsFixtures.candidates;
import static com.umadjo.api.domain.attachment.repository.AttachmentTotalsFixtures.stored;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.umadjo.api.domain.attachment.dto.AttachmentUsageResponse;
import com.umadjo.api.domain.attachment.dto.CleanupPreviewResponse;
import com.umadjo.api.domain.attachment.repository.AttachmentRepository;
import com.umadjo.api.domain.transaction.repository.TransactionRepository;
import com.umadjo.api.infra.exception.exceptions.InvalidFieldException;
import com.umadjo.api.infra.storage.StorageProperties;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class AttachmentAdminServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), TimeConfig.ZONE);

    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private TransactionRepository transactionRepository;

    private AttachmentAdminService service;

    @BeforeEach
    void setUp() {
        service = new AttachmentAdminService(attachmentRepository, transactionRepository,
                new StorageProperties(null, null, null, 943_718_400L), CLOCK);
    }

    @Test
    @DisplayName("usage: bytes e quantidade dos anexos não arquivados, somados no banco, e a cota configurada")
    void usage() {
        when(attachmentRepository.sumStored()).thenReturn(stored(3_355_443, 12));

        assertThat(service.usage()).isEqualTo(new AttachmentUsageResponse(3_355_443, 943_718_400L, 12));
    }

    @Test
    @DisplayName("preview: contagem, bytes, primeiro e último mês e lançamentos de firstMonth até o fim de until")
    void preview() {
        when(attachmentRepository.findCleanupCandidates(LocalDate.of(2026, 5, 31)))
                .thenReturn(candidates(12, 3_355_443, "2025-12", "2026-05"));
        when(transactionRepository.countByDateBetween(LocalDate.of(2025, 12, 1), LocalDate.of(2026, 5, 31))).thenReturn(58L);

        assertThat(service.preview("2026-05"))
                .isEqualTo(new CleanupPreviewResponse("2026-05", 12, 3_355_443, "2025-12", "2026-05", 58));
    }

    @Test
    @DisplayName("preview sem nada a limpar: 200 com count 0, meses nulos e zeros, sem contar lançamentos")
    void previewEmpty() {
        when(attachmentRepository.findCleanupCandidates(LocalDate.of(2026, 2, 28))).thenReturn(candidates(0, 0, null, null));

        assertThat(service.preview("2026-02")).isEqualTo(new CleanupPreviewResponse("2026-02", 0, 0, null, null, 0));
        verifyNoInteractions(transactionRepository);
    }

    @Test
    @DisplayName("preview com until no mês atual ou inválido: 400 em until, sem consultar o banco")
    void previewInvalid() {
        assertThatThrownBy(() -> service.preview("2026-06")).isInstanceOf(InvalidFieldException.class)
                .hasMessage(CleanupMonth.NOT_PAST);
        assertThatThrownBy(() -> service.preview(null)).isInstanceOf(InvalidFieldException.class)
                .hasMessage(CleanupMonth.INVALID);
        verifyNoInteractions(attachmentRepository, transactionRepository);
    }

    @Test
    @DisplayName("preview no limite: until = mês passado considera até o último dia dele")
    void previewLastMonth() {
        when(attachmentRepository.findCleanupCandidates(LocalDate.of(2026, 5, 31))).thenReturn(candidates(0, 0, null, null));

        service.preview("2026-05");

        verify(attachmentRepository).findCleanupCandidates(LocalDate.of(2026, 5, 31));
    }
}
