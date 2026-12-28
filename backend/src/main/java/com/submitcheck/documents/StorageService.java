package com.submitcheck.documents;

public interface StorageService {
    void store(String key, byte[] content);
    byte[] load(String key);
    void delete(String key);
}
