package com.umadjo.api.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.umadjo.api.infra.exception.exceptions.StorageException;
import com.umadjo.api.infra.exception.exceptions.StorageObjectNotFoundException;

class LocalAttachmentStorageTest {

    private static final byte[] CONTENT = "%PDF-1.7 conteúdo".getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path tempDir;

    private Path baseDir;
    private LocalAttachmentStorage storage;

    @BeforeEach
    void setUp() {
        baseDir = tempDir.resolve("data/uploads");
        storage = new LocalAttachmentStorage(baseDir);
    }

    private void save(String key) {
        storage.save(key, new ByteArrayInputStream(CONTENT), CONTENT.length, "application/pdf");
    }

    @Test
    @DisplayName("cria o diretório base que falta ao iniciar")
    void createsBaseDir() {
        assertThat(baseDir).isDirectory();
        assertThat(storage.baseDir()).isEqualTo(baseDir.toAbsolutePath().normalize());
    }

    @Test
    @DisplayName("save cria os diretórios de ano e mês, grava o conteúdo e não deixa arquivo temporário")
    void saveAndOpen() throws IOException {
        save("2026/11/abc.pdf");

        Path file = baseDir.resolve("2026/11/abc.pdf");
        assertThat(file).isRegularFile().hasBinaryContent(CONTENT);
        try (Stream<Path> files = Files.list(file.getParent())) {
            assertThat(files).containsExactly(file);
        }
        try (InputStream in = storage.open("2026/11/abc.pdf")) {
            assertThat(in.readAllBytes()).isEqualTo(CONTENT);
        }
    }

    @Test
    @DisplayName("delete apaga o arquivo, e apagar o que não existe não é erro")
    void delete() {
        save("2026/11/abc.pdf");

        storage.delete("2026/11/abc.pdf");

        assertThat(baseDir.resolve("2026/11/abc.pdf")).doesNotExist();
        assertThatCode(() -> storage.delete("2026/11/abc.pdf")).doesNotThrowAnyException();
        assertThatCode(() -> storage.delete("2030/01/nunca-existiu.pdf")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("open do que não existe: StorageObjectNotFoundException com a chave")
    void openMissing() {
        assertThatThrownBy(() -> storage.open("2026/11/sumiu.pdf"))
                .isInstanceOf(StorageObjectNotFoundException.class)
                .hasMessageContaining("2026/11/sumiu.pdf")
                .extracting(ex -> ((StorageObjectNotFoundException) ex).getKey())
                .isEqualTo("2026/11/sumiu.pdf");
    }

    @Test
    @DisplayName("chave com .. ou caminho absoluto, que sairia do diretório base, é recusada em save, open e delete")
    void rejectsKeysOutsideBaseDir() throws IOException {
        Path outside = tempDir.resolve("fora.txt");
        Files.writeString(outside, "não pode ser lido nem apagado");
        String absolute = outside.toAbsolutePath().toString();

        for (String key : new String[] { "../fora.txt", "2026/../../fora.txt", "../../data/uploads/../fora.txt", absolute, "", "  ", ".", "2026/.." }) {
            assertThatThrownBy(() -> storage.open(key)).as(key).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> storage.delete(key)).as(key).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> save(key)).as(key).isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(outside).exists().hasContent("não pode ser lido nem apagado");
    }

    @Test
    @DisplayName("falha ao ler o conteúdo enviado: StorageException e nenhum arquivo pela metade")
    void failedWriteLeavesNothing() throws IOException {
        InputStream broken = new InputStream() {
            private int sent;

            @Override
            public int read() throws IOException {
                if (sent++ < 10) {
                    return 'x';
                }
                throw new IOException("conexão caiu");
            }
        };

        assertThatThrownBy(() -> storage.save("2026/11/parcial.pdf", broken, 100, "application/pdf"))
                .isInstanceOf(StorageException.class)
                .hasMessageContaining("2026/11/parcial.pdf");

        try (Stream<Path> files = Files.list(baseDir.resolve("2026/11"))) {
            assertThat(files).isEmpty();
        }
    }

    @Test
    @DisplayName("diretório base que não pode ser criado: falha na subida com mensagem clara")
    void baseDirNotCreatable() throws IOException {
        Path file = tempDir.resolve("arquivo-comum");
        Files.writeString(file, "x");

        assertThatThrownBy(() -> new LocalAttachmentStorage(file.resolve("uploads")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Não foi possível criar o diretório de anexos")
                .hasMessageContaining("STORAGE_PATH");
    }
}
