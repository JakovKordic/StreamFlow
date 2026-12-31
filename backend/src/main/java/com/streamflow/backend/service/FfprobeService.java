package com.streamflow.backend.service;

import com.streamflow.backend.exception.InvalidMediaFileException;
import com.streamflow.backend.media.MediaType;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import com.streamflow.backend.media.MediaMetadata;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class FfprobeService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String probe(Path inputFile) throws IOException, InterruptedException {
        List<String> command = List.of(
                "ffprobe",
                "-v", "quiet",
                "-print_format", "json",
                "-show_format",
                "-show_streams",
                inputFile.toString()
        );
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try (var inputStream = process.getInputStream()) {
            inputStream.transferTo(outputStream);
        }

        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IOException(outputStream.toString());
        }
        return outputStream.toString(StandardCharsets.UTF_8);
    }

    public MediaMetadata probeMetadata(Path inputFile) throws IOException, InterruptedException {
        String json = probe(inputFile);
        JsonNode root = objectMapper.readTree(json);

        JsonNode streams = root.get("streams");

        JsonNode videoStream = null;
        JsonNode audioStream = null;

        for (JsonNode stream : streams) {
            String codecType = stream.get("codec_type").asString();

            if ("video".equals(codecType) && videoStream == null) {
                videoStream = stream;
            }

            if ("audio".equals(codecType) && audioStream == null) {
                audioStream = stream;
            }
        }

        if (videoStream == null && audioStream == null) {
            throw new InvalidMediaFileException(
                    "No supported audio or video stream found in file: " + inputFile
            );
        }

        String videoCodec = videoStream != null
                ? videoStream.get("codec_name").asString()
                : null;

        String audioCodec = audioStream != null
                ? audioStream.get("codec_name").asString()
                : null;

        Integer width = videoStream != null
                ? videoStream.get("width").asInt()
                : null;

        Integer height = videoStream != null
                ? videoStream.get("height").asInt()
                : null;

        Integer sampleRate = audioStream != null
                ? Integer.valueOf(audioStream.get("sample_rate").asString())
                : null;

        Integer channels = audioStream != null
                ? audioStream.get("channels").asInt()
                : null;

        JsonNode format = root.get("format");
        double duration = format.get("duration").asDouble();

        MediaType mediaType = videoStream != null
                ? MediaType.VIDEO
                : MediaType.AUDIO;

        return new MediaMetadata(
                mediaType,
                videoCodec,
                audioCodec,
                width,
                height,
                sampleRate,
                channels,
                duration
        );
    }
}