package com.streamflow.backend.service;

import com.streamflow.backend.config.StorageProperties;
import com.streamflow.backend.exception.StoredFileNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class StorageServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldStoreFileSuccessfully() throws IOException {
        StorageProperties properties = new StorageProperties();
        properties.setUploadDir(tempDir.toString());
        StorageService storageService = new StorageService(properties);
        storageService.init();

        byte[] content = "test video content".getBytes();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "video.mp4",
                "video/mp4",
                content
        );
        String storedFilename = storageService.store(file);
        Path storedFile = tempDir.resolve(storedFilename);

        assertTrue(Files.exists(storedFile));
        assertArrayEquals(content, Files.readAllBytes(storedFile));
    }

    @Test
    void shouldLoadExistingFile() throws IOException {
        StorageProperties properties = new StorageProperties();
        properties.setUploadDir(tempDir.toString());
        StorageService storageService = new StorageService(properties);
        storageService.init();

        String filename = "video.mp4";
        Path expectedPath = tempDir.resolve(filename);
        Files.writeString(expectedPath, "test video content");

        Path actualPath = storageService.load(filename);

        assertEquals(expectedPath, actualPath);
        assertTrue(Files.isRegularFile(actualPath));
    }

    @Test
    void shouldThrowExceptionWhenFileDoesNotExist() throws IOException {
        StorageProperties properties = new StorageProperties();
        properties.setUploadDir(tempDir.toString());
        StorageService storageService = new StorageService(properties);
        storageService.init();

        assertThrows(
                StoredFileNotFoundException.class,
                () -> storageService.load("nonexistent.mp4")
        );
    }

    @Test
    void shouldThrowExceptionWhenFilenameEscapesRootDirectory() throws IOException {
        StorageProperties properties = new StorageProperties();
        properties.setUploadDir(tempDir.toString());
        StorageService storageService = new StorageService(properties);
        storageService.init();

        assertThrows(
                IllegalArgumentException.class,
                () -> storageService.load("../outside.mp4")
        );
    }
}