package com.streamflow.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FfmpegServiceTest {

    @TempDir
    Path tempDir;

    private final FfmpegService ffmpegService = new FfmpegService();

    @Test
    void shouldTranscodeVideoSuccessfully() throws Exception {
        URL resource = getClass()
                .getClassLoader()
                .getResource("media/test-video.mp4");

        if (resource == null) {
            throw new IllegalStateException(
                    "Test video not found: media/test-video.mp4"
            );
        }

        Path inputFile = Path.of(resource.toURI());
        Path outputFile = tempDir.resolve("transcoded-video.mp4");

        ffmpegService.transcode(inputFile, outputFile);

        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);
    }
}