package com.umadjo.api.infra.storage;

import java.io.InputStream;
import java.net.URI;

import com.umadjo.api.infra.exception.exceptions.StorageException;
import com.umadjo.api.infra.exception.exceptions.StorageObjectNotFoundException;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Slf4j
public class S3AttachmentStorage implements AttachmentStorage, AutoCloseable {

    private final S3Client client;
    private final String bucket;

    public S3AttachmentStorage(S3Client client, String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    public static S3AttachmentStorage connect(StorageProperties.S3 properties) {
        S3Client client = buildClient(properties);
        S3AttachmentStorage storage = new S3AttachmentStorage(client, properties.bucket());
        try {
            storage.verifyBucket(properties.endpoint());
        } catch (RuntimeException ex) {
            client.close();
            throw ex;
        }
        log.info("Anexos gravados no bucket {} em {}", properties.bucket(), properties.endpoint());
        return storage;
    }

    static S3Client buildClient(StorageProperties.S3 properties) {
        return S3Client.builder()
                .endpointOverride(URI.create(properties.endpoint()))
                .region(Region.of(properties.region()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(properties.accessKey(), properties.secretKey())))
                .forcePathStyle(properties.pathStyle())
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .build();
    }

    void verifyBucket(String endpoint) {
        try {
            client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
        } catch (S3Exception ex) {
            String reason = switch (ex.statusCode()) {
                case 401, 403 -> "credenciais inválidas ou sem permissão no bucket (confira STORAGE_S3_ACCESS_KEY e STORAGE_S3_SECRET_KEY)";
                case 404 -> "o bucket não existe (confira STORAGE_S3_BUCKET)";
                case 301, 400 -> "o provedor recusou a requisição, HTTP " + ex.statusCode()
                        + " (confira STORAGE_S3_REGION, STORAGE_S3_ENDPOINT e STORAGE_S3_PATH_STYLE)";
                default -> "o provedor respondeu HTTP " + ex.statusCode();
            };
            throw new IllegalStateException("Não foi possível acessar o bucket '" + bucket + "' em " + endpoint + ": " + reason + ".");
        } catch (SdkException ex) {
            throw new IllegalStateException("Não foi possível conectar ao storage S3 em " + endpoint + " (bucket '" + bucket
                    + "'): " + ex.getMessage() + " Confira STORAGE_S3_ENDPOINT e STORAGE_S3_REGION.");
        }
    }

    @Override
    public void save(String key, InputStream content, long sizeBytes, String contentType) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .contentLength(sizeBytes)
                .build();
        try {
            client.putObject(request, RequestBody.fromInputStream(content, sizeBytes));
        } catch (RuntimeException ex) {
            throw failure("gravar", key, ex);
        }
    }

    @Override
    public InputStream open(String key) {
        try {
            return client.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (NoSuchKeyException ex) {
            throw new StorageObjectNotFoundException(key);
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                throw new StorageObjectNotFoundException(key);
            }
            throw failure("abrir", key, ex);
        } catch (RuntimeException ex) {
            throw failure("abrir", key, ex);
        }
    }

    @Override
    public void delete(String key) {
        try {
            client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (S3Exception ex) {
            if (ex.statusCode() != 404) {
                throw failure("apagar", key, ex);
            }
        } catch (RuntimeException ex) {
            throw failure("apagar", key, ex);
        }
    }

    @Override
    public void close() {
        client.close();
    }

    private StorageException failure(String action, String key, RuntimeException ex) {
        return new StorageException("Falha no storage S3 ao " + action + " o arquivo " + key + " no bucket " + bucket
                + ": " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
    }
}
