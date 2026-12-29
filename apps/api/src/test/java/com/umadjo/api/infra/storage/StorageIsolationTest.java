package com.umadjo.api.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StorageIsolationTest {

    private static final Path MAIN = Path.of("src/main/java");
    private static final Path STORAGE = MAIN.resolve("com/umadjo/api/infra/storage");

    @Test
    @DisplayName("só infra/storage importa o AWS SDK, e nenhum código cita o Supabase")
    void awsSdkOnlyInsideStorage() throws IOException {
        try (Stream<Path> files = Files.walk(MAIN)) {
            List<Path> sources = files.filter(path -> path.toString().endsWith(".java")).toList();
            assertThat(sources).isNotEmpty();

            List<Path> awsOutsideStorage = sources.stream()
                    .filter(path -> !path.startsWith(STORAGE))
                    .filter(path -> read(path).contains("software.amazon.awssdk"))
                    .toList();
            List<Path> supabase = sources.stream()
                    .filter(path -> read(path).toLowerCase().contains("supabase"))
                    .toList();

            assertThat(awsOutsideStorage).isEmpty();
            assertThat(supabase).isEmpty();
        }
    }

    private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
