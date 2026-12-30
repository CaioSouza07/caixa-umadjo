package com.umadjo.api.domain.attachment.backup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class BackupFiles {

    private BackupFiles() {
    }

    public static void deleteQuietly(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            log.warn("Não foi possível apagar o arquivo temporário {}: {}", file, ex.getMessage());
        }
    }
}
