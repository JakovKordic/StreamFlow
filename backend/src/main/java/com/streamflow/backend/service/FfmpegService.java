package com.streamflow.backend.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class FfmpegService {

    public void transcode(Path inputFile, Path outputFile)
            throws IOException, InterruptedException {

        List<String> command = List.of(
                "ffmpeg",
                "-y",
                "-i", inputFile.toString(),
                "-c:v", "libx264",
                "-preset", "medium",
                "-crf", "23",
                "-c:a", "aac",
                "-b:a", "128k",
                outputFile.toString()
        );

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);

        Process process = processBuilder.start();

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try (var inputStream = process.getInputStream()) {
            inputStream.transferTo(output);
        }

        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new IOException(
                    "FFmpeg transcoding failed: " + output
            );
        }
    }

    public void transcodeAudio(Path inputFile, Path outputFile)
            throws IOException, InterruptedException {

        List<String> command = List.of(
                "ffmpeg",
                "-y",
                "-i", inputFile.toString(),
                "-vn",
                "-c:a", "aac",
                "-b:a", "192k",
                outputFile.toString()
        );

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);

        Process process = processBuilder.start();

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try (var inputStream = process.getInputStream()) {
            inputStream.transferTo(output);
        }

        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new IOException(
                    "FFmpeg audio transcoding failed: " + output
            );
        }
    }

    public void generateThumbnail(Path inputFile, Path outputFile)
            throws IOException, InterruptedException {
        List<String> command = List.of(
                "ffmpeg",
                "-y",
                "-ss", "00:00:01",
                "-i", inputFile.toString(),
                "-frames:v", "1",
                "-q:v", "2",
                outputFile.toString()
        );

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);

        Process process = processBuilder.start();

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try (var inputStream = process.getInputStream()) {
            inputStream.transferTo(output);
        }

        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new IOException(
                    "FFmpeg thumbnail generation failed: " + output
            );
        }
    }
}