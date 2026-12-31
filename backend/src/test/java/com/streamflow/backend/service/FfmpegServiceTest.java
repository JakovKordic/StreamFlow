package com.streamflow.backend.service;

import com.streamflow.backend.media.MediaMetadata;
import com.streamflow.backend.media.MediaType;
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

        assertEquals(MediaType.VIDEO, metadata.mediaType());
        assertEquals("h264", metadata.videoCodec());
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

    @Test
    void shouldTranscodeAudioSuccessfully() throws Exception {
        Path inputFile = tempDir.resolve("test-audio.mp3");
        Path outputFile = tempDir.resolve("transcoded-audio.m4a");

        ProcessBuilder processBuilder = new ProcessBuilder(
                "ffmpeg",
                "-y",
                "-f", "lavfi",
                "-i", "sine=frequency=1000:duration=2",
                "-c:a", "libmp3lame",
                inputFile.toString()
        );

        Process process = processBuilder.start();
        int exitCode = process.waitFor();

        assertEquals(0, exitCode, "Failed to generate test audio.");

        ffmpegService.transcodeAudio(inputFile, outputFile);

        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);

        MediaMetadata metadata = ffprobeService.probeMetadata(outputFile);

        assertEquals(MediaType.AUDIO, metadata.mediaType());
        assertEquals("aac", metadata.audioCodec());
        assertNull(metadata.videoCodec());
        assertEquals(2.0, metadata.duration(), 0.2);
    }
}