package com.umadjo.api.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.umadjo.api.infra.storage.StorageProperties.StorageType;

class StorageConfigTest {

    @TempDir
    Path tempDir;

    private final ApplicationContextRunner runner = new ApplicationContextRunner().withUserConfiguration(StorageConfig.class);

    @Test
    @DisplayName("sem storage.type: usa o disco, no caminho configurado")
    void localByDefault() {
        runner.withPropertyValues("storage.local.path=" + tempDir.resolve("uploads"))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(AttachmentStorage.class)).isInstanceOf(LocalAttachmentStorage.class);
                    assertThat(((LocalAttachmentStorage) context.getBean(AttachmentStorage.class)).baseDir())
                            .isEqualTo(tempDir.resolve("uploads").toAbsolutePath().normalize());
                    assertThat(context.getBean(StorageProperties.class).type()).isEqualTo(StorageType.LOCAL);
                });
    }

    @Test
    @DisplayName("type=local explícito, em qualquer caixa, ou vazio: cria o LocalAttachmentStorage")
    void localExplicit() {
        for (String type : new String[] { "local", "LOCAL", "" }) {
            runner.withPropertyValues("storage.type=" + type, "storage.local.path=" + tempDir.resolve("uploads"))
                    .run(context -> assertThat(context.getBean(AttachmentStorage.class)).as(type).isInstanceOf(LocalAttachmentStorage.class));
        }
    }

    @Test
    @DisplayName("type=s3 sem endpoint, região, bucket e chaves: a API não sobe e a mensagem lista as variáveis")
    void s3WithoutConfiguration() {
        runner.withPropertyValues("storage.type=s3").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause()
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Configuração de storage incompleta: com STORAGE_TYPE=s3, preencha STORAGE_S3_ENDPOINT, "
                            + "STORAGE_S3_REGION, STORAGE_S3_BUCKET, STORAGE_S3_ACCESS_KEY, STORAGE_S3_SECRET_KEY.");
        });
    }

    @Test
    @DisplayName("type=s3 com parte das variáveis: a mensagem diz só as que faltam, e espaço em branco conta como vazio")
    void s3PartialConfiguration() {
        runner.withPropertyValues("storage.type=S3", "storage.s3.endpoint=https://s3.exemplo.com", "storage.s3.region=sa-east-1",
                "storage.s3.bucket=   ", "storage.s3.access-key=chave").run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure()).rootCause()
                            .hasMessage("Configuração de storage incompleta: com STORAGE_TYPE=s3, preencha STORAGE_S3_BUCKET, STORAGE_S3_SECRET_KEY.");
                });
    }

    @Test
    @DisplayName("type=s3 com endpoint que não é URL: a API não sobe")
    void s3InvalidEndpoint() {
        runner.withPropertyValues("storage.type=s3", "storage.s3.endpoint=abc.supabase.co", "storage.s3.region=sa-east-1",
                "storage.s3.bucket=comprovantes", "storage.s3.access-key=chave", "storage.s3.secret-key=segredo").run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("STORAGE_S3_ENDPOINT inválido");
                });
    }

    @Test
    @DisplayName("type desconhecido: a API não sobe")
    void unknownType() {
        runner.withPropertyValues("storage.type=ftp").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasStackTraceContaining("Failed to bind properties under 'storage.type'");
        });
    }

    @Test
    @DisplayName("StorageProperties: padrões de caminho e path-style, e validate não exige nada no local")
    void propertiesDefaults() {
        var properties = new StorageProperties(null, null, null, null);

        assertThat(properties.type()).isEqualTo(StorageType.LOCAL);
        assertThat(properties.local().path()).isEqualTo("./data/uploads");
        assertThat(properties.s3().pathStyle()).isTrue();
        assertThat(properties.quotaBytes()).isEqualTo(10L * 1024 * 1024 * 1024);
        assertThat(properties.s3().missingVariables()).hasSize(5);
        properties.validate();
        assertThat(new StorageProperties.Local("  ").path()).isEqualTo("./data/uploads");
        assertThat(new StorageProperties.S3(null, null, null, null, null, false).pathStyle()).isFalse();
    }

    @Test
    @DisplayName("storage.quota-bytes: lido da configuração; zero ou negativo impede a API de subir")
    void quota() {
        runner.withPropertyValues("storage.local.path=" + tempDir.resolve("uploads"), "storage.quota-bytes=943718400")
                .run(context -> assertThat(context.getBean(StorageProperties.class).quotaBytes()).isEqualTo(943_718_400L));
        runner.withPropertyValues("storage.local.path=" + tempDir.resolve("uploads"), "storage.quota-bytes=0").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("STORAGE_QUOTA_BYTES inválido");
        });
    }
}
