package com.streamflow.backend.service;

import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

@Service
public class FfprobeService {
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
}