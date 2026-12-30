package com.umadjo.api.infra.storage;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("storage")
public record StorageProperties(StorageType type, Local local, S3 s3, Long quotaBytes) {

    public static final String DEFAULT_LOCAL_PATH = "./data/uploads";
    public static final long DEFAULT_QUOTA_BYTES = 10L * 1024 * 1024 * 1024;

    public enum StorageType { LOCAL, S3 }

    public StorageProperties {
        type = type == null ? StorageType.LOCAL : type;
        local = local == null ? new Local(null) : local;
        s3 = s3 == null ? new S3(null, null, null, null, null, null) : s3;
        quotaBytes = quotaBytes == null ? DEFAULT_QUOTA_BYTES : quotaBytes;
    }

    public void validate() {
        if (quotaBytes <= 0) {
            throw new IllegalStateException("STORAGE_QUOTA_BYTES inválido: informe a cota em bytes, maior que zero (ex.: 943718400 para 900 MB).");
        }
        if (type != StorageType.S3) {
            return;
        }
        List<String> missing = s3.missingVariables();
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Configuração de storage incompleta: com STORAGE_TYPE=s3, preencha "
                    + String.join(", ", missing) + ".");
        }
        if (!s3.hasValidEndpoint()) {
            throw new IllegalStateException("STORAGE_S3_ENDPOINT inválido: use a URL completa do provedor, começando com https:// ou http://.");
        }
    }

    public record Local(String path) {

        public Local {
            path = isBlank(path) ? DEFAULT_LOCAL_PATH : path.strip();
        }
    }

    public record S3(String endpoint, String region, String bucket, String accessKey, String secretKey, Boolean pathStyle) {

        public S3 {
            endpoint = trimToNull(endpoint);
            region = trimToNull(region);
            bucket = trimToNull(bucket);
            accessKey = trimToNull(accessKey);
            secretKey = trimToNull(secretKey);
            pathStyle = pathStyle == null ? Boolean.TRUE : pathStyle;
        }

        public List<String> missingVariables() {
            List<String> missing = new ArrayList<>();
            if (endpoint == null) {
                missing.add("STORAGE_S3_ENDPOINT");
            }
            if (region == null) {
                missing.add("STORAGE_S3_REGION");
            }
            if (bucket == null) {
                missing.add("STORAGE_S3_BUCKET");
            }
            if (accessKey == null) {
                missing.add("STORAGE_S3_ACCESS_KEY");
            }
            if (secretKey == null) {
                missing.add("STORAGE_S3_SECRET_KEY");
            }
            return missing;
        }

        boolean hasValidEndpoint() {
            try {
                URI uri = URI.create(endpoint);
                return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                        && uri.getHost() != null;
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }

        @Override
        public String toString() {
            return "S3[endpoint=" + endpoint + ", region=" + region + ", bucket=" + bucket + ", pathStyle=" + pathStyle + "]";
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String trimToNull(String value) {
        return isBlank(value) ? null : value.strip();
    }
}
