package com.umadjo.api.domain.attachment.backup;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.umadjo.api.infra.exception.exceptions.StorageObjectNotFoundException;
import com.umadjo.api.infra.storage.AttachmentStorage;

public class InMemoryAttachmentStorage implements AttachmentStorage {

    private final Map<String, byte[]> files = new ConcurrentHashMap<>();
    private final List<String> deleted = new ArrayList<>();

    @Override
    public void save(String key, InputStream content, long sizeBytes, String contentType) {
        try {
            files.put(key, content.readAllBytes());
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Override
    public InputStream open(String key) {
        byte[] content = files.get(key);
        if (content == null) {
            throw new StorageObjectNotFoundException(key);
        }
        return new ByteArrayInputStream(content);
    }

    @Override
    public void delete(String key) {
        files.remove(key);
        deleted.add(key);
    }

    public void put(String key, byte[] content) {
        files.put(key, content);
    }

    public boolean contains(String key) {
        return files.containsKey(key);
    }

    public List<String> deleted() {
        return deleted;
    }
}
