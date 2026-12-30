package com.umadjo.api.domain.transaction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.umadjo.api.domain.attachment.entity.Attachment;
import com.umadjo.api.domain.attachment.repository.AttachmentRepository;
import com.umadjo.api.domain.attachment.repository.AttachmentTotalsFixtures;
import com.umadjo.api.domain.attachment.service.AttachmentService;
import com.umadjo.api.domain.settings.service.CashSettingsService;
import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionOrigin;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.mapper.TransactionMapper;
import com.umadjo.api.domain.transaction.repository.TransactionRepository;
import com.umadjo.api.infra.storage.AttachmentStorage;
import com.umadjo.api.infra.storage.StorageProperties;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class TransactionReceiptFlowTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-20T15:00:00Z"), TimeConfig.ZONE);

    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private AttachmentStorage storage;
    @Mock
    private CashSettingsService cashSettingsService;

    private TransactionService service;
    private Transaction transaction;

    @BeforeEach
    void setUp() {
        AttachmentService attachmentService = new AttachmentService(attachmentRepository, storage,
                new StorageProperties(null, null, null, null), CLOCK);
        lenient().when(attachmentRepository.sumStored()).thenReturn(AttachmentTotalsFixtures.stored(0, 0));
        service = new TransactionService(transactionRepository, new TransactionMapper(), cashSettingsService, attachmentService, CLOCK);
        Instant created = Instant.parse("2026-11-01T10:00:00Z");
        transaction = new Transaction(UUID.randomUUID(), LocalDate.of(2026, 11, 1), "Oferta", "oferta", TransactionType.IN,
                TransactionOrigin.MANUAL, 100L, created, created, null);
        when(transactionRepository.findById(transaction.getId())).thenReturn(Optional.of(transaction));
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    private static void complete(int status) {
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        if (status == TransactionSynchronization.STATUS_COMMITTED) {
            synchronizations.forEach(TransactionSynchronization::afterCommit);
        }
        synchronizations.forEach(synchronization -> synchronization.afterCompletion(status));
    }

    private static MockMultipartFile pdf() {
        return new MockMultipartFile("file", "novo.pdf", "application/pdf", "%PDF-1.7 novo".getBytes());
    }

    private void attachmentSaveReturnsArgument() {
        when(attachmentRepository.save(any(Attachment.class))).thenAnswer(invocation -> {
            Attachment attachment = invocation.getArgument(0);
            attachment.setId(UUID.randomUUID());
            return attachment;
        });
    }

    @Test
    @DisplayName("substituição: grava o novo, e o arquivo antigo só é apagado depois do commit")
    void replaceDeletesOldOnlyAfterCommit() {
        Attachment previous = new Attachment(UUID.randomUUID(), "2026/10/antigo.pdf", "antigo.pdf", "application/pdf", 10L, null,
                Instant.parse("2026-10-01T10:00:00Z"));
        transaction.setReceipt(previous);
        attachmentSaveReturnsArgument();
        when(transactionRepository.save(transaction)).thenReturn(transaction);

        service.attachReceipt(transaction.getId(), pdf());

        verify(storage).save(anyString(), any(InputStream.class), anyLong(), anyString());
        verify(attachmentRepository).delete(previous);
        verify(storage, never()).delete(anyString());

        complete(TransactionSynchronization.STATUS_COMMITTED);

        verify(storage).delete("2026/10/antigo.pdf");
        verify(storage, never()).delete(transaction.getReceipt().getStorageKey());
    }

    @Test
    @DisplayName("substituição desfeita no banco: o arquivo novo é apagado e o antigo fica")
    void replaceRolledBack() {
        Attachment previous = new Attachment(UUID.randomUUID(), "2026/10/antigo.pdf", "antigo.pdf", "application/pdf", 10L, null,
                Instant.parse("2026-10-01T10:00:00Z"));
        transaction.setReceipt(previous);
        attachmentSaveReturnsArgument();
        when(transactionRepository.save(transaction)).thenThrow(new DataIntegrityViolationException("falhou"));
        var newKey = ArgumentCaptor.forClass(String.class);

        assertThatThrownBy(() -> service.attachReceipt(transaction.getId(), pdf())).isInstanceOf(DataIntegrityViolationException.class);
        verify(storage).save(newKey.capture(), any(InputStream.class), anyLong(), anyString());

        complete(TransactionSynchronization.STATUS_ROLLED_BACK);

        verify(storage).delete(newKey.getValue());
        verify(storage, never()).delete("2026/10/antigo.pdf");
    }

    @Test
    @DisplayName("excluir o lançamento: o arquivo do comprovante só some do storage depois do commit")
    void deleteTransactionDeletesFileAfterCommit() {
        Attachment receipt = new Attachment(UUID.randomUUID(), "2026/11/nota.pdf", "nota.pdf", "application/pdf", 10L, null,
                Instant.parse("2026-11-01T10:00:00Z"));
        transaction.setReceipt(receipt);

        service.delete(transaction.getId());

        verify(transactionRepository).delete(transaction);
        verify(attachmentRepository).delete(receipt);
        verify(storage, never()).delete(anyString());

        complete(TransactionSynchronization.STATUS_COMMITTED);

        verify(storage).delete("2026/11/nota.pdf");
        assertThat(transaction.getReceipt()).isSameAs(receipt);
    }
}
