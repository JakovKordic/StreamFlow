package com.streamflow.backend.service;

import com.streamflow.backend.exception.InvalidMediaFileException;
import com.streamflow.backend.media.MediaMetadata;
import com.streamflow.backend.media.MediaType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class FfprobeServiceTest {

    @TempDir
    Path tempDir;

    private final FfprobeService ffprobeService = new FfprobeService();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldReadVideoMetadataSuccessfully() throws Exception {
        URL resource = getClass().getClassLoader().getResource("media/test-video.mp4");

        if(resource == null) {
            throw new IllegalStateException("Test video not found: media/test-video.mp4");
        }
        Path inputFile = Path.of(resource.toURI());

        String json = ffprobeService.probe(inputFile);
        JsonNode root = objectMapper.readTree(json);
        JsonNode streams = root.get("streams");
        JsonNode firstStream = streams.get(0);
        String codecName = firstStream.get("codec_name").asString();
        int width = firstStream.get("width").asInt();
        int height = firstStream.get("height").asInt();

        assertEquals("h264", codecName);
        assertEquals(1280, width);
        assertEquals(720, height);

        JsonNode format = root.get("format");
        double duration = format.get("duration").asDouble();
        assertEquals(5.0, duration, 0.1);

        assertTrue(json.contains("streams"));
        assertTrue(json.contains("format"));
        assertTrue(json.contains("h264"));
    }

    @Test
    void shouldReturnMediaMetadata() throws Exception {
        URL resource = getClass().getClassLoader().getResource("media/test-video.mp4");
        if(resource == null) {
            throw new IllegalStateException("Test video not found: media/test-video.mp4");
        }
        Path inputFile = Path.of(resource.toURI());

        MediaMetadata metadata = ffprobeService.probeMetadata(inputFile);

        assertEquals(MediaType.VIDEO, metadata.mediaType());
        assertEquals("h264", metadata.videoCodec());
        assertNull(metadata.audioCodec());
        assertEquals(1280, metadata.width());
        assertEquals(720, metadata.height());
        assertEquals(5.0, metadata.duration(), 0.1);
    }

    @Test
    void shouldReadAudioMetadataSuccessfully() throws Exception {
        Path audioFile = tempDir.resolve("test-audio.mp3");

        ProcessBuilder audioProcessBuilder = new ProcessBuilder(
                "ffmpeg",
                "-y",
                "-f", "lavfi",
                "-i", "sine=frequency=1000:duration=1",
                "-c:a", "libmp3lame",
                audioFile.toString()
        );

        Process audioProcess = audioProcessBuilder.start();
        int exitCode = audioProcess.waitFor();

        if (exitCode != 0) {
            throw new IOException("Failed to generate test audio file.");
        }

        MediaMetadata metadata = ffprobeService.probeMetadata(audioFile);

        assertEquals(MediaType.AUDIO, metadata.mediaType());
        assertEquals("mp3", metadata.audioCodec());
        assertNull(metadata.videoCodec());
        assertNull(metadata.width());
        assertNull(metadata.height());
        assertNotNull(metadata.sampleRate());
        assertNotNull(metadata.channels());
        assertEquals(1.0, metadata.duration(), 0.1);
    }
}