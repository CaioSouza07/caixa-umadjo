package com.umadjo.api.infra.storage;

import java.nio.file.Path;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(StorageProperties.class)
public class StorageConfig {

    @Bean
    public AttachmentStorage attachmentStorage(StorageProperties properties) {
        properties.validate();
        return switch (properties.type()) {
            case LOCAL -> new LocalAttachmentStorage(Path.of(properties.local().path()));
            case S3 -> S3AttachmentStorage.connect(properties.s3());
        };
    }
}
