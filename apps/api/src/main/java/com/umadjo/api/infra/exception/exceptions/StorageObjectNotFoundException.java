package com.umadjo.api.infra.exception.exceptions;

public class StorageObjectNotFoundException extends StorageException {

    private final String key;

    public StorageObjectNotFoundException(String key) {
        super("Arquivo não encontrado no storage: " + key);
        this.key = key;
    }

    public String getKey() {
        return key;
    }
}
