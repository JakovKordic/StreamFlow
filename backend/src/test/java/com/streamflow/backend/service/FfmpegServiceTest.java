package com.streamflow.backend.service;

import com.streamflow.backend.media.MediaMetadata;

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
    private final FfprobeService ffprobeService = new FfprobeService();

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

    @Test
    void shouldProduceValidVideoAfterTranscoding() throws Exception {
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

        MediaMetadata metadata = ffprobeService.probeMetadata(outputFile);

        assertEquals("h264", metadata.codecName());
        assertEquals(1280, metadata.width());
        assertEquals(720, metadata.height());
        assertEquals(5.0, metadata.duration(),0.1);
    }

    @Test
    void shouldGenerateThumbnailSuccessfully() throws Exception {
        URL resource = getClass()
                .getClassLoader()
                .getResource("media/test-video.mp4");

        if (resource == null) {
            throw new IllegalStateException(
                    "Test video not found: media/test-video.mp4"
            );
        }

        Path inputFile = Path.of(resource.toURI());
        Path outputFile = tempDir.resolve("thumbnail.jpg");

        ffmpegService.generateThumbnail(inputFile, outputFile);

        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);

        String contentType = Files.probeContentType(outputFile);
        assertEquals("image/jpeg", contentType);
    }
}