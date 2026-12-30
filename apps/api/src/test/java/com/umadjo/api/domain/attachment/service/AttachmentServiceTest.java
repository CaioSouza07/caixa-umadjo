package com.umadjo.api.domain.attachment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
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
import com.umadjo.api.domain.attachment.repository.StoredAttachmentsTotals;
import com.umadjo.api.infra.exception.exceptions.AttachmentArchivedException;
import com.umadjo.api.infra.exception.exceptions.AttachmentNotFoundException;
import com.umadjo.api.infra.exception.exceptions.AttachmentTooLargeException;
import com.umadjo.api.infra.exception.exceptions.InvalidAttachmentException;
import com.umadjo.api.infra.exception.exceptions.StorageException;
import com.umadjo.api.infra.exception.exceptions.StorageObjectNotFoundException;
import com.umadjo.api.infra.exception.exceptions.StorageQuotaExceededException;
import com.umadjo.api.infra.storage.AttachmentStorage;
import com.umadjo.api.infra.storage.StorageProperties;
import com.umadjo.api.infra.time.TimeConfig;

@ExtendWith(MockitoExtension.class)
class AttachmentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T02:30:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, TimeConfig.ZONE);
    private static final long QUOTA = 100L * 1024 * 1024;

    @Mock
    private AttachmentRepository repository;
    @Mock
    private AttachmentStorage storage;

    private AttachmentService service;

    @BeforeEach
    void setUp() {
        service = new AttachmentService(repository, storage, new StorageProperties(null, null, null, QUOTA), CLOCK);
        lenient().when(repository.sumStored()).thenReturn(totals(0, 0));
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    static MockMultipartFile file(String name, byte[] content) {
        return new MockMultipartFile("file", name, "application/octet-stream", content);
    }

    static byte[] pdf(int size) {
        byte[] content = Arrays.copyOf(AttachmentFileTypeTest.PDF, size);
        Arrays.fill(content, AttachmentFileTypeTest.PDF.length, size, (byte) 'x');
        return content;
    }

    private static void complete(int status) {
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        if (status == TransactionSynchronization.STATUS_COMMITTED) {
            synchronizations.forEach(TransactionSynchronization::afterCommit);
        }
        synchronizations.forEach(synchronization -> synchronization.afterCompletion(status));
    }

    private void saveReturnsArgument() {
        when(repository.save(any(Attachment.class))).thenAnswer(invocation -> {
            Attachment attachment = invocation.getArgument(0);
            attachment.setId(UUID.randomUUID());
            return attachment;
        });
    }

    private static StoredAttachmentsTotals totals(long bytes, long count) {
        return AttachmentTotalsFixtures.stored(bytes, count);
    }

    private static Attachment stored(String key) {
        return new Attachment(UUID.randomUUID(), key, "nota.pdf", "application/pdf", 1234L, null, NOW);
    }

    @Test
    @DisplayName("upload: grava no storage com chave AAAA/MM/<uuid>.<ext> no mês de São Paulo e o tipo detectado, depois salva a linha")
    void upload() throws Exception {
        saveReturnsArgument();
        byte[] content = pdf(2000);
        var keys = ArgumentCaptor.forClass(String.class);
        doAnswer(invocation -> {
            InputStream in = invocation.getArgument(1);
            assertThat(in.readAllBytes()).isEqualTo(content);
            verify(repository, never()).save(any());
            return null;
        }).when(storage).save(keys.capture(), any(InputStream.class), eq(2000L), eq("application/pdf"));

        Attachment attachment = service.upload(new MockMultipartFile("file", "nota.pdf", "image/png", content), null);

        assertThat(keys.getValue()).matches("2026/11/[0-9a-f-]{36}\\.pdf");
        assertThat(attachment.getId()).isNotNull();
        assertThat(attachment.getStorageKey()).isEqualTo(keys.getValue());
        assertThat(attachment.getOriginalName()).isEqualTo("nota.pdf");
        assertThat(attachment.getContentType()).isEqualTo("application/pdf");
        assertThat(attachment.getSizeBytes()).isEqualTo(2000L);
        assertThat(attachment.getArchivedIn()).isNull();
        assertThat(attachment.getCreatedAt()).isEqualTo(NOW);

        complete(TransactionSynchronization.STATUS_COMMITTED);
        verify(storage, never()).delete(anyString());
    }

    @Test
    @DisplayName("upload: JPEG e PNG viram .jpg e .png, com Content-Type detectado e não o enviado")
    void uploadImages() {
        saveReturnsArgument();

        Attachment jpeg = service.upload(file("foto.jpeg", AttachmentFileTypeTest.JPEG), null);
        Attachment png = service.upload(file("print", AttachmentFileTypeTest.PNG), null);

        assertThat(jpeg.getStorageKey()).endsWith(".jpg");
        assertThat(jpeg.getContentType()).isEqualTo("image/jpeg");
        assertThat(png.getStorageKey()).endsWith(".png");
        assertThat(png.getContentType()).isEqualTo("image/png");
        assertThat(png.getOriginalName()).isEqualTo("print");
    }

    @Test
    @DisplayName("upload sem arquivo ou vazio: 'Selecione um arquivo.' sem tocar no storage nem no banco")
    void uploadMissing() {
        assertThatThrownBy(() -> service.upload(null, null))
                .isInstanceOf(InvalidAttachmentException.class)
                .hasMessage("Selecione um arquivo.");
        assertThatThrownBy(() -> service.upload(file("vazio.pdf", new byte[0]), null))
                .isInstanceOf(InvalidAttachmentException.class)
                .hasMessage("Selecione um arquivo.");
        verifyNoInteractions(storage, repository);
    }

    @Test
    @DisplayName("upload de .exe renomeado para .pdf ou texto renomeado para .png: recusado pelo conteúdo")
    void uploadWrongType() {
        assertThatThrownBy(() -> service.upload(new MockMultipartFile("file", "nota.pdf", "application/pdf", AttachmentFileTypeTest.EXE), null))
                .isInstanceOf(InvalidAttachmentException.class)
                .hasMessage("Envie um arquivo PDF, JPG ou PNG.");
        assertThatThrownBy(() -> service.upload(new MockMultipartFile("file", "foto.png", "image/png", "só texto".getBytes()), null))
                .isInstanceOf(InvalidAttachmentException.class)
                .hasMessage("Envie um arquivo PDF, JPG ou PNG.");
        verifyNoInteractions(storage, repository);
    }

    @Test
    @DisplayName("upload maior que 5 MB: 413 mesmo se o limite do multipart for aumentado; exatamente 5 MB passa")
    void uploadTooLarge() {
        assertThatThrownBy(() -> service.upload(file("grande.pdf", pdf((int) AttachmentService.MAX_SIZE_BYTES + 1)), null))
                .isInstanceOf(AttachmentTooLargeException.class)
                .hasMessage("Arquivo muito grande: o máximo é 5 MB.");
        verifyNoInteractions(storage, repository);

        saveReturnsArgument();
        assertThat(service.upload(file("limite.pdf", pdf((int) AttachmentService.MAX_SIZE_BYTES)), null).getSizeBytes())
                .isEqualTo(AttachmentService.MAX_SIZE_BYTES);
    }

    @Test
    @DisplayName("upload que falha no banco: o rollback apaga o arquivo recém-enviado (compensação)")
    void uploadCompensatesWhenDatabaseFails() {
        when(repository.save(any(Attachment.class))).thenThrow(new DataIntegrityViolationException("falhou"));
        var keys = ArgumentCaptor.forClass(String.class);

        assertThatThrownBy(() -> service.upload(file("nota.pdf", pdf(100)), null)).isInstanceOf(DataIntegrityViolationException.class);
        verify(storage).save(keys.capture(), any(InputStream.class), anyLong(), anyString());
        verify(storage, never()).delete(anyString());

        complete(TransactionSynchronization.STATUS_ROLLED_BACK);

        verify(storage).delete(keys.getValue());
    }

    @Test
    @DisplayName("upload desfeito por falha no commit: a compensação que também falha só registra aviso")
    void uploadCompensationFailureIsLogged() {
        saveReturnsArgument();
        doThrow(new StorageException("bucket fora do ar")).when(storage).delete(anyString());

        service.upload(file("nota.pdf", pdf(100)), null);

        assertThatCode(() -> complete(TransactionSynchronization.STATUS_UNKNOWN)).doesNotThrowAnyException();
        verify(storage).delete(anyString());
    }

    @Test
    @DisplayName("upload que falha no storage: nada é salvo no banco e nada a compensar")
    void uploadStorageFailure() {
        doThrow(new StorageException("rede")).when(storage).save(anyString(), any(InputStream.class), anyLong(), anyString());

        assertThatThrownBy(() -> service.upload(file("nota.pdf", pdf(100)), null)).isInstanceOf(StorageException.class);

        verify(repository, never()).save(any());
        assertThat(TransactionSynchronizationManager.getSynchronizations()).isEmpty();
    }

    @Test
    @DisplayName("cota: upload que passaria da cota responde 'Armazenamento cheio' sem gravar no storage nem no banco")
    void uploadOverQuota() {
        when(repository.sumStored()).thenReturn(totals(QUOTA - 99, 3));

        assertThatThrownBy(() -> service.upload(file("nota.pdf", pdf(100)), null))
                .isInstanceOf(StorageQuotaExceededException.class)
                .hasMessage("Armazenamento cheio. Peça a um administrador para limpar anexos antigos.");
        verifyNoInteractions(storage);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("cota: ficar exatamente na cota é permitido")
    void uploadExactlyAtQuota() {
        saveReturnsArgument();
        when(repository.sumStored()).thenReturn(totals(QUOTA - 100, 3));

        assertThat(service.upload(file("nota.pdf", pdf(100)), null).getSizeBytes()).isEqualTo(100L);
        verify(storage).save(anyString(), any(InputStream.class), eq(100L), eq("application/pdf"));
    }

    @Test
    @DisplayName("cota na troca: conta o uso final (sai o antigo, entra o novo)")
    void uploadReplacingConsidersFinalUsage() {
        saveReturnsArgument();
        Attachment previous = new Attachment(UUID.randomUUID(), "2026/11/antigo.pdf", "antigo.pdf", "application/pdf", 300L, null, NOW);
        when(repository.sumStored()).thenReturn(totals(QUOTA, 3));

        assertThat(service.upload(file("nota.pdf", pdf(300)), previous).getSizeBytes()).isEqualTo(300L);
        assertThatThrownBy(() -> service.upload(file("nota.pdf", pdf(301)), previous))
                .isInstanceOf(StorageQuotaExceededException.class);
    }

    @Test
    @DisplayName("cota na troca de um comprovante já arquivado: o antigo não libera nada")
    void uploadReplacingArchivedFreesNothing() {
        Attachment archived = new Attachment(UUID.randomUUID(), null, "antigo.pdf", "application/pdf", 300L, "backup.zip", NOW);
        when(repository.sumStored()).thenReturn(totals(QUOTA, 3));

        assertThatThrownBy(() -> service.upload(file("nota.pdf", pdf(100)), archived))
                .isInstanceOf(StorageQuotaExceededException.class);
        verifyNoInteractions(storage);
    }

    @Test
    @DisplayName("delete: apaga a linha na hora e o arquivo só depois do commit")
    void deleteAfterCommit() {
        Attachment attachment = stored("2026/11/antigo.pdf");

        service.delete(attachment);

        verify(repository).delete(attachment);
        verify(storage, never()).delete(anyString());

        complete(TransactionSynchronization.STATUS_COMMITTED);

        verify(storage).delete("2026/11/antigo.pdf");
    }

    @Test
    @DisplayName("delete com rollback: o arquivo continua no storage")
    void deleteRolledBack() {
        service.delete(stored("2026/11/antigo.pdf"));

        complete(TransactionSynchronization.STATUS_ROLLED_BACK);

        verify(storage, never()).delete(anyString());
    }

    @Test
    @DisplayName("delete depois do commit que falha no storage: só aviso no log, sem exceção")
    void deleteFailureIsLogged() {
        doThrow(new StorageException("rede")).when(storage).delete("2026/11/antigo.pdf");
        service.delete(stored("2026/11/antigo.pdf"));

        assertThatCode(() -> complete(TransactionSynchronization.STATUS_COMMITTED)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("delete de comprovante arquivado: apaga a linha e não há arquivo para apagar")
    void deleteArchived() {
        Attachment attachment = stored(null);
        attachment.setArchivedIn("backup-2026-11.zip");

        service.delete(attachment);

        verify(repository).delete(attachment);
        assertThat(TransactionSynchronizationManager.getSynchronizations()).isEmpty();
    }

    @Test
    @DisplayName("open: devolve nome, tipo, tamanho e o stream do storage")
    void open() {
        Attachment attachment = stored("2026/11/abc.pdf");
        InputStream content = new ByteArrayInputStream(new byte[] { 1 });
        when(repository.findById(attachment.getId())).thenReturn(Optional.of(attachment));
        when(storage.open("2026/11/abc.pdf")).thenReturn(content);

        var result = service.open(attachment.getId());

        assertThat(result.fileName()).isEqualTo("nota.pdf");
        assertThat(result.contentType()).isEqualTo("application/pdf");
        assertThat(result.sizeBytes()).isEqualTo(1234L);
        assertThat(result.content()).isSameAs(content);
    }

    @Test
    @DisplayName("open de anexo inexistente: 404 'Comprovante não encontrado'")
    void openNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.open(id))
                .isInstanceOf(AttachmentNotFoundException.class)
                .hasMessage("Comprovante não encontrado");
        verifyNoInteractions(storage);
    }

    @Test
    @DisplayName("open de anexo arquivado: 410 com o nome do backup, sem ir ao storage")
    void openArchived() {
        Attachment attachment = stored(null);
        attachment.setArchivedIn("backup-2026-11.zip");
        when(repository.findById(attachment.getId())).thenReturn(Optional.of(attachment));

        assertThatThrownBy(() -> service.open(attachment.getId()))
                .isInstanceOf(AttachmentArchivedException.class)
                .hasMessage("Comprovante arquivado no backup backup-2026-11.zip.");
        verifyNoInteractions(storage);
    }

    @Test
    @DisplayName("open com a linha no banco e o arquivo sumido do storage: propaga StorageObjectNotFoundException")
    void openMissingFile() {
        Attachment attachment = stored("2026/11/sumiu.pdf");
        when(repository.findById(attachment.getId())).thenReturn(Optional.of(attachment));
        when(storage.open("2026/11/sumiu.pdf")).thenThrow(new StorageObjectNotFoundException("2026/11/sumiu.pdf"));

        assertThatThrownBy(() -> service.open(attachment.getId())).isInstanceOf(StorageObjectNotFoundException.class);
    }

    @Test
    @DisplayName("nome original: sem caminho, sem caracteres de controle, cortado em 150 e com padrão quando sobra vazio")
    void sanitizeName() {
        assertThat(AttachmentService.sanitizeName("C:\\Users\\caio\\Desktop\\nota.pdf", AttachmentFileType.PDF)).isEqualTo("nota.pdf");
        assertThat(AttachmentService.sanitizeName("../../etc/passwd.png", AttachmentFileType.PNG)).isEqualTo("passwd.png");
        assertThat(AttachmentService.sanitizeName("no\u0000ta\r\n\t.pdf", AttachmentFileType.PDF)).isEqualTo("nota.pdf");
        assertThat(AttachmentService.sanitizeName("fatura\u202Efdp.exe", AttachmentFileType.PDF)).isEqualTo("faturafdp.exe");
        assertThat(AttachmentService.sanitizeName("  recibo de março.jpg  ", AttachmentFileType.JPEG)).isEqualTo("recibo de março.jpg");
        assertThat(AttachmentService.sanitizeName(null, AttachmentFileType.JPEG)).isEqualTo("comprovante.jpg");
        assertThat(AttachmentService.sanitizeName("pasta/", AttachmentFileType.PDF)).isEqualTo("comprovante.pdf");
        assertThat(AttachmentService.sanitizeName("\u0007", AttachmentFileType.PNG)).isEqualTo("comprovante.png");

        String longName = "😀".repeat(149) + "abc.pdf";
        String cut = AttachmentService.sanitizeName(longName, AttachmentFileType.PDF);
        assertThat(cut.codePointCount(0, cut.length())).isEqualTo(150);
        assertThat(cut).endsWith("😀a");
    }

    @Test
    @DisplayName("chave: ano e mês com zero à esquerda e UUID novo a cada chamada")
    void buildKey() {
        String first = AttachmentService.buildKey(LocalDate.of(2027, 1, 31), AttachmentFileType.PNG);
        String second = AttachmentService.buildKey(LocalDate.of(2027, 1, 31), AttachmentFileType.PNG);

        assertThat(first).matches("2027/01/[0-9a-f-]{36}\\.png");
        assertThat(first).isNotEqualTo(second);
    }
}
