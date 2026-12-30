package com.streamflow.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URL;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FfprobeServiceTest {

    @TempDir
    Path tempDir;

    private final FfprobeService ffprobeService = new FfprobeService();

    @Test
    void shouldReadVideoMetadataSuccessfully() throws Exception {
        URL resource = getClass().getClassLoader().getResource("media/test-video.mp4");

        if(resource == null) {
            throw new IllegalStateException("Test video not found: media/test-video.mp4");
        }
        Path inputFile = Path.of(resource.toURI());

        String json = ffprobeService.probe(inputFile);

        assertTrue(json.contains("streams"));
        assertTrue(json.contains("format"));
        assertTrue(json.contains("h264"));
    }
}