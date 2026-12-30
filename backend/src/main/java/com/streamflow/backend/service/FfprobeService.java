package com.streamflow.backend.service;

import com.streamflow.backend.exception.InvalidMediaFileException;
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

        for (JsonNode stream : streams) {
            if ("video".equals(stream.get("codec_type").asString())) {
                videoStream = stream;
                break;
            }
        }

        if (videoStream == null) {
            throw new InvalidMediaFileException(
                    "No video stream found in file: " + inputFile
            );
        }

        String codecName = videoStream.get("codec_name").asString();
        int width = videoStream.get("width").asInt();
        int height = videoStream.get("height").asInt();

        JsonNode format = root.get("format");
        double duration = format.get("duration").asDouble();

        return new MediaMetadata(codecName, width, height, duration);
    }
}