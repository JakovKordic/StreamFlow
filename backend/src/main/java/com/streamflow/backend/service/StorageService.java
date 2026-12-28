package com.streamflow.backend.service;

import com.streamflow.backend.exception.StoredFileNotFoundException;
import com.streamflow.backend.config.StorageProperties;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class StorageService {

    private final Path rootLocation;

    public StorageService(StorageProperties storageProperties) {
        this.rootLocation = Path.of(storageProperties.getUploadDir())
                .toAbsolutePath()
                .normalize();
    }

    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(rootLocation);
    }

    public String store(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Cannot store an empty file.");
        }

        String filename = UUID.randomUUID().toString();
        Path destination = rootLocation.resolve(filename);
        try (var inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination);
        }

        return filename;
    }

    public void delete(String filename) throws IOException {
        Path file = rootLocation.resolve(filename).normalize();

        if (!file.startsWith(rootLocation)) {
            throw new IllegalArgumentException("Invalid storage filename.");
        }

        Files.deleteIfExists(file);
    }

    public Path load(String filename) {
        Path file = rootLocation.resolve(filename).normalize();
        if (!file.startsWith(rootLocation)) {
            throw new IllegalArgumentException("Invalid storage filename.");
        }
        if (!Files.isRegularFile(file)) {
            throw new StoredFileNotFoundException("Stored file not found.");
        }

        return file;
    }
}