package com.streamflow.backend.service;

import com.streamflow.backend.config.StorageProperties;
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
}