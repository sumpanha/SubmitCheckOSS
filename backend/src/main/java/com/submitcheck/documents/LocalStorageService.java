package com.submitcheck.documents;

import com.submitcheck.config.SubmitCheckProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
public class LocalStorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalStorageService.class);
    private final Path baseDir;

    public LocalStorageService(SubmitCheckProperties properties) {
        String configuredDir = properties.storage() != null && properties.storage().localDir() != null
                ? properties.storage().localDir()
                : "./data/uploads";
        this.baseDir = Paths.get(configuredDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.baseDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize local storage directory: " + this.baseDir, ex);
        }
    }

    @Override
    public void store(String key, byte[] content) {
        Path target = resolveSafe(key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file.", ex);
        }
    }

    @Override
    public byte[] load(String key) {
        Path target = resolveSafe(key);
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read stored file.", ex);
        }
    }

    @Override
    public void delete(String key) {
        Path target = resolveSafe(key);
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            log.warn("Could not delete stored file {}: {}", key, ex.getMessage());
        }
    }

    private Path resolveSafe(String key) {
        Path resolved = baseDir.resolve(key).normalize();
        if (!resolved.startsWith(baseDir)) {
            throw new SecurityException("Invalid storage key path traversal attempt.");
        }
        return resolved;
    }
}
