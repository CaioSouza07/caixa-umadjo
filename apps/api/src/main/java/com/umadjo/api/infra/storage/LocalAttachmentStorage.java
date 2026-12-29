package com.umadjo.api.infra.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.umadjo.api.infra.exception.exceptions.StorageException;
import com.umadjo.api.infra.exception.exceptions.StorageObjectNotFoundException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LocalAttachmentStorage implements AttachmentStorage {

    private final Path baseDir;

    public LocalAttachmentStorage(Path baseDir) {
        this.baseDir = baseDir.toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.baseDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Não foi possível criar o diretório de anexos " + this.baseDir
                    + " (confira STORAGE_PATH e a permissão de escrita): " + ex.getMessage(), ex);
        }
        log.info("Anexos gravados no disco, em {}", this.baseDir);
    }

    public Path baseDir() {
        return baseDir;
    }

    @Override
    public void save(String key, InputStream content, long sizeBytes, String contentType) {
        Path target = resolve(key);
        Path temp = null;
        try {
            Files.createDirectories(target.getParent());
            temp = Files.createTempFile(target.getParent(), ".upload-", ".tmp");
            Files.copy(content, temp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            deleteTemp(temp);
            throw new StorageException("Falha ao gravar o arquivo " + key + " no disco", ex);
        }
    }

    @Override
    public InputStream open(String key) {
        Path path = resolve(key);
        try {
            return Files.newInputStream(path);
        } catch (NoSuchFileException ex) {
            throw new StorageObjectNotFoundException(key);
        } catch (IOException ex) {
            throw new StorageException("Falha ao abrir o arquivo " + key + " no disco", ex);
        }
    }

    @Override
    public void delete(String key) {
        Path path = resolve(key);
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            throw new StorageException("Falha ao apagar o arquivo " + key + " do disco", ex);
        }
    }

    private Path resolve(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Chave de storage vazia");
        }
        Path path;
        try {
            path = baseDir.resolve(key).normalize();
        } catch (InvalidPathException ex) {
            throw new IllegalArgumentException("Chave de storage inválida: " + key, ex);
        }
        if (!path.startsWith(baseDir) || path.equals(baseDir)) {
            throw new IllegalArgumentException("Chave de storage fora do diretório de anexos: " + key);
        }
        return path;
    }

    private void deleteTemp(Path temp) {
        if (temp == null) {
            return;
        }
        try {
            Files.deleteIfExists(temp);
        } catch (IOException ex) {
            log.warn("Não foi possível apagar o arquivo temporário {}: {}", temp, ex.getMessage());
        }
    }
}
