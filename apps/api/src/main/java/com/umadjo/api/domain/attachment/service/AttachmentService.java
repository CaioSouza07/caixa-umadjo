package com.umadjo.api.domain.attachment.service;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.umadjo.api.domain.attachment.dto.AttachmentContent;
import com.umadjo.api.domain.attachment.entity.Attachment;
import com.umadjo.api.domain.attachment.repository.AttachmentRepository;
import com.umadjo.api.infra.exception.exceptions.AttachmentArchivedException;
import com.umadjo.api.infra.exception.exceptions.AttachmentNotFoundException;
import com.umadjo.api.infra.exception.exceptions.AttachmentTooLargeException;
import com.umadjo.api.infra.exception.exceptions.InvalidAttachmentException;
import com.umadjo.api.infra.exception.exceptions.StorageException;
import com.umadjo.api.infra.exception.exceptions.StorageQuotaExceededException;
import com.umadjo.api.infra.storage.AttachmentStorage;
import com.umadjo.api.infra.storage.StorageProperties;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttachmentService {

    public static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;
    public static final String MISSING_FILE = "Selecione um arquivo.";
    public static final String INVALID_TYPE = "Envie um arquivo PDF, JPG ou PNG.";
    public static final String TOO_LARGE = "Arquivo muito grande: o máximo é 5 MB.";
    public static final String NOT_FOUND = "Comprovante não encontrado";
    public static final String QUOTA_EXCEEDED = "Armazenamento cheio. Peça a um administrador para limpar anexos antigos.";
    static final int MAX_NAME_LENGTH = 150;

    private final AttachmentRepository repository;
    private final AttachmentStorage storage;
    private final StorageProperties storageProperties;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public Attachment upload(MultipartFile file, Attachment replaced) {
        if (file == null || file.isEmpty()) {
            throw new InvalidAttachmentException(MISSING_FILE);
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new AttachmentTooLargeException(TOO_LARGE);
        }
        AttachmentFileType type = AttachmentFileType.detect(readHeader(file))
                .orElseThrow(() -> new InvalidAttachmentException(INVALID_TYPE));
        checkQuota(file.getSize(), replaced);

        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
        String key = buildKey(LocalDate.now(clock), type);
        try (InputStream content = file.getInputStream()) {
            storage.save(key, content, file.getSize(), type.contentType());
        } catch (IOException ex) {
            throw new StorageException("Falha ao ler o arquivo enviado para " + key, ex);
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    deleteQuietly(key, "upload desfeito no banco");
                }
            }
        });

        Attachment attachment = new Attachment(null, key, sanitizeName(file.getOriginalFilename(), type),
                type.contentType(), file.getSize(), null, now);
        return repository.save(attachment);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void delete(Attachment attachment) {
        repository.delete(attachment);
        String key = attachment.getStorageKey();
        if (key == null) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteQuietly(key, "comprovante removido");
            }
        });
    }

    @Transactional(readOnly = true)
    public AttachmentContent open(UUID id) {
        Attachment attachment = repository.findById(id)
                .orElseThrow(() -> new AttachmentNotFoundException(NOT_FOUND));
        if (attachment.isArchived()) {
            throw new AttachmentArchivedException(attachment.getArchivedIn() == null
                    ? "Comprovante arquivado no backup."
                    : "Comprovante arquivado no backup " + attachment.getArchivedIn() + ".");
        }
        InputStream content = storage.open(attachment.getStorageKey());
        return new AttachmentContent(attachment.getOriginalName(), attachment.getContentType(), attachment.getSizeBytes(), content);
    }

    private void checkQuota(long newBytes, Attachment replaced) {
        long freedBytes = replaced == null || replaced.isArchived() ? 0 : replaced.getSizeBytes();
        long usedAfter = repository.sumStored().getBytes() - freedBytes + newBytes;
        if (usedAfter > storageProperties.quotaBytes()) {
            throw new StorageQuotaExceededException(QUOTA_EXCEEDED);
        }
    }

    static String buildKey(LocalDate date, AttachmentFileType type) {
        return "%04d/%02d/%s.%s".formatted(date.getYear(), date.getMonthValue(), UUID.randomUUID(), type.extension());
    }

    static String sanitizeName(String originalName, AttachmentFileType type) {
        String name = originalName == null ? "" : originalName;
        int separator = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        name = name.substring(separator + 1);
        StringBuilder clean = new StringBuilder();
        name.codePoints()
                .filter(codePoint -> !Character.isISOControl(codePoint) && Character.getType(codePoint) != Character.FORMAT)
                .forEach(clean::appendCodePoint);
        name = clean.toString().strip();
        if (name.isEmpty()) {
            name = "comprovante." + type.extension();
        }
        if (name.codePointCount(0, name.length()) > MAX_NAME_LENGTH) {
            name = name.substring(0, name.offsetByCodePoints(0, MAX_NAME_LENGTH)).strip();
        }
        return name;
    }

    private byte[] readHeader(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(AttachmentFileType.HEADER_SIZE);
        } catch (IOException ex) {
            throw new StorageException("Falha ao ler o arquivo enviado", ex);
        }
    }

    private void deleteQuietly(String key, String reason) {
        try {
            storage.delete(key);
        } catch (RuntimeException ex) {
            log.warn("Não foi possível apagar o arquivo {} do storage ({}); ele ficou órfão: {}", key, reason, ex.getMessage());
        }
    }
}
