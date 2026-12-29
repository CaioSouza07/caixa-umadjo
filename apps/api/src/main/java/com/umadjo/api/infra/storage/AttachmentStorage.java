package com.umadjo.api.infra.storage;

import java.io.InputStream;

public interface AttachmentStorage {

    void save(String key, InputStream content, long sizeBytes, String contentType);

    InputStream open(String key);

    void delete(String key);
}
