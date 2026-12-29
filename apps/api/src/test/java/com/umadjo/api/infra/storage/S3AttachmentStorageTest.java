package com.umadjo.api.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.umadjo.api.infra.exception.exceptions.StorageException;
import com.umadjo.api.infra.exception.exceptions.StorageObjectNotFoundException;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

class S3AttachmentStorageTest {

    private static final String BUCKET = "comprovantes";
    private static final String KEY = "2026/11/abc.pdf";
    private static final byte[] CONTENT = "%PDF-1.7 comprovante".getBytes(StandardCharsets.UTF_8);

    private S3Client client;
    private S3AttachmentStorage storage;

    @BeforeEach
    void setUp() {
        client = mock(S3Client.class);
        storage = new S3AttachmentStorage(client, BUCKET);
    }

    private static S3Exception s3Error(int status) {
        return (S3Exception) S3Exception.builder().statusCode(status).message("erro " + status).build();
    }

    @Test
    @DisplayName("save: PutObject com bucket, chave, Content-Type detectado e tamanho, em streaming")
    void save() throws Exception {
        storage.save(KEY, new ByteArrayInputStream(CONTENT), CONTENT.length, "application/pdf");

        var request = ArgumentCaptor.forClass(PutObjectRequest.class);
        var body = ArgumentCaptor.forClass(RequestBody.class);
        verify(client).putObject(request.capture(), body.capture());
        assertThat(request.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(request.getValue().key()).isEqualTo(KEY);
        assertThat(request.getValue().contentType()).isEqualTo("application/pdf");
        assertThat(request.getValue().contentLength()).isEqualTo(CONTENT.length);
        assertThat(body.getValue().optionalContentLength()).contains((long) CONTENT.length);
        try (InputStream in = body.getValue().contentStreamProvider().newStream()) {
            assertThat(in.readAllBytes()).isEqualTo(CONTENT);
        }
    }

    @Test
    @DisplayName("open: GetObject com bucket e chave, devolvendo o stream do objeto")
    void open() throws Exception {
        when(client.getObject(any(GetObjectRequest.class))).thenReturn(new ResponseInputStream<>(
                GetObjectResponse.builder().contentLength((long) CONTENT.length).build(),
                AbortableInputStream.create(new ByteArrayInputStream(CONTENT))));

        try (InputStream in = storage.open(KEY)) {
            assertThat(in.readAllBytes()).isEqualTo(CONTENT);
        }

        var request = ArgumentCaptor.forClass(GetObjectRequest.class);
        verify(client).getObject(request.capture());
        assertThat(request.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(request.getValue().key()).isEqualTo(KEY);
    }

    @Test
    @DisplayName("open: NoSuchKeyException, ou 404 sem esse código, vira StorageObjectNotFoundException")
    void openMissing() {
        when(client.getObject(any(GetObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().statusCode(404).message("NoSuchKey").build())
                .thenThrow(s3Error(404));

        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> storage.open(KEY))
                    .isInstanceOf(StorageObjectNotFoundException.class)
                    .hasMessageContaining(KEY);
        }
    }

    @Test
    @DisplayName("delete: DeleteObject com bucket e chave; 404 do provedor não é erro")
    void delete() {
        storage.delete(KEY);

        var request = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(client).deleteObject(request.capture());
        assertThat(request.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(request.getValue().key()).isEqualTo(KEY);

        when(client.deleteObject(any(DeleteObjectRequest.class))).thenThrow(s3Error(404));
        assertThatCode(() -> storage.delete(KEY)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("erro do SDK (rede, credencial, provedor fora) vira StorageException com a chave, sem classe da AWS como causa")
    void sdkErrors() {
        when(client.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenThrow(SdkClientException.create("timeout"));
        when(client.getObject(any(GetObjectRequest.class))).thenThrow(s3Error(403));
        when(client.deleteObject(any(DeleteObjectRequest.class))).thenThrow(s3Error(500));

        assertThatThrownBy(() -> storage.save(KEY, new ByteArrayInputStream(CONTENT), CONTENT.length, "application/pdf"))
                .isExactlyInstanceOf(StorageException.class)
                .hasMessageContaining(KEY)
                .hasNoCause();
        assertThatThrownBy(() -> storage.open(KEY))
                .isExactlyInstanceOf(StorageException.class)
                .hasMessageContaining(KEY)
                .hasNoCause();
        assertThatThrownBy(() -> storage.delete(KEY))
                .isExactlyInstanceOf(StorageException.class)
                .hasMessageContaining(KEY)
                .hasNoCause();
    }

    @Test
    @DisplayName("provedor fora do ar no upload: a nova tentativa do SDK sem stream relível também vira StorageException")
    void retryWithoutResettableStream() {
        when(client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(new IllegalStateException("Content input stream does not support mark/reset, and was already read once."));

        assertThatThrownBy(() -> storage.save(KEY, new ByteArrayInputStream(CONTENT), CONTENT.length, "application/pdf"))
                .isExactlyInstanceOf(StorageException.class)
                .hasMessageContaining(KEY)
                .hasMessageContaining("mark/reset");
    }

    @Test
    @DisplayName("verifyBucket: HeadBucket no bucket configurado")
    void verifyBucket() {
        storage.verifyBucket("https://s3.exemplo.com");

        var request = ArgumentCaptor.forClass(HeadBucketRequest.class);
        verify(client).headBucket(request.capture());
        assertThat(request.getValue().bucket()).isEqualTo(BUCKET);
    }

    @Test
    @DisplayName("verifyBucket: credencial errada, bucket inexistente ou rede fora impedem a subida com mensagem clara")
    void verifyBucketFailures() {
        when(client.headBucket(any(HeadBucketRequest.class)))
                .thenThrow(s3Error(403))
                .thenThrow(s3Error(404))
                .thenThrow(s3Error(400))
                .thenThrow(SdkClientException.create("Unable to execute HTTP request: Connection refused"));

        assertThatThrownBy(() -> storage.verifyBucket("https://s3.exemplo.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("bucket 'comprovantes'")
                .hasMessageContaining("https://s3.exemplo.com")
                .hasMessageContaining("credenciais inválidas")
                .hasMessageContaining("STORAGE_S3_SECRET_KEY");
        assertThatThrownBy(() -> storage.verifyBucket("https://s3.exemplo.com"))
                .hasMessageContaining("o bucket não existe")
                .hasMessageContaining("STORAGE_S3_BUCKET");
        assertThatThrownBy(() -> storage.verifyBucket("https://s3.exemplo.com"))
                .hasMessageContaining("HTTP 400")
                .hasMessageContaining("STORAGE_S3_REGION");
        assertThatThrownBy(() -> storage.verifyBucket("https://s3.exemplo.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Não foi possível conectar")
                .hasMessageContaining("Connection refused")
                .hasMessageContaining("STORAGE_S3_ENDPOINT");
    }

    @Test
    @DisplayName("buildClient: endpoint, região e credenciais da configuração, sem expor a secret key")
    void buildClient() {
        var properties = new StorageProperties.S3("https://abc.supabase.co/storage/v1/s3", "sa-east-1", BUCKET,
                "chave-de-teste", "segredo-de-teste", true);

        try (S3Client built = S3AttachmentStorage.buildClient(properties)) {
            assertThat(built.serviceClientConfiguration().region()).isEqualTo(Region.SA_EAST_1);
            assertThat(built.serviceClientConfiguration().endpointOverride()).contains(URI.create("https://abc.supabase.co/storage/v1/s3"));
        }
        assertThat(properties.toString()).doesNotContain("segredo-de-teste").doesNotContain("chave-de-teste");
    }

    @Test
    @DisplayName("close fecha o S3Client")
    void close() {
        storage.close();

        verify(client).close();
    }
}
