package com.streamflow.backend.kafka;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import com.streamflow.backend.media.MediaMetadata;
import com.streamflow.backend.service.FfmpegService;
import com.streamflow.backend.service.FfprobeService;
import com.streamflow.backend.service.MediaFileService;
import com.streamflow.backend.media.MediaType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;

@Component
public class MediaTranscodingJobHandler {

    private static final Logger log =
            LoggerFactory.getLogger(MediaTranscodingJobHandler.class);

    private final FfmpegService ffmpegService;
    private final MediaFileService mediaFileService;
    private final FfprobeService ffprobeService;

    public MediaTranscodingJobHandler(
            FfmpegService ffmpegService,
            MediaFileService mediaFileService,
            FfprobeService ffprobeService
    ) {
        this.ffmpegService = ffmpegService;
        this.mediaFileService = mediaFileService;
        this.ffprobeService = ffprobeService;
    }

    public void handle(MediaTranscodingJob job) throws IOException, InterruptedException {
        Path inputFile = mediaFileService.getFilePath(job.mediaFileId());

        String fileName = inputFile.getFileName().toString();
        int extensionIndex = fileName.lastIndexOf('.');
        String baseName = extensionIndex > 0
                ? fileName.substring(0, extensionIndex)
                : fileName;

        MediaMetadata inputMetadata = ffprobeService.probeMetadata(inputFile);

        MediaType mediaType = inputMetadata.mediaType();

        String outputExtension = switch (mediaType) {
            case VIDEO -> ".mp4";
            case AUDIO -> ".m4a";
        };

        Path outputFile = inputFile.resolveSibling(
                baseName + "-transcoded" + outputExtension
        );

        Path thumbnailFile = inputFile.resolveSibling(
                baseName + "-thumbnail.jpg"
        );
        MediaMetadata metadata;
        try {
            if (mediaType == MediaType.VIDEO) {
                ffmpegService.transcode(inputFile, outputFile);
                ffmpegService.generateThumbnail(outputFile, thumbnailFile);
            } else {
                ffmpegService.transcodeAudio(inputFile, outputFile);
            }

            metadata = ffprobeService.probeMetadata(outputFile);

            mediaFileService.completeProcessing(
                    job.mediaFileId(),
                    outputFile,
                    mediaType == MediaType.VIDEO ? thumbnailFile : null,
                    mediaType
            );

            log.info(
                    "Successfully transcoded media file {}: type={}, videoCodec={}, audioCodec={}, resolution={}x{}, duration={}s",
                    job.mediaFileId(),
                    metadata.mediaType(),
                    metadata.videoCodec(),
                    metadata.audioCodec(),
                    metadata.width(),
                    metadata.height(),
                    metadata.duration()
            );
        } catch (IOException | InterruptedException | RuntimeException exception) {
            cleanupFailedOutput(outputFile, thumbnailFile, exception);

            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            throw exception;
        }
    }

    private void cleanupFailedOutput(
            Path outputFile,
            Path thumbnailFile,
            Exception originalException
    ) {
        try {
            Files.deleteIfExists(outputFile);
        } catch (IOException cleanupException) {
            originalException.addSuppressed(cleanupException);

            log.error(
                    "Failed to delete incomplete transcoded file: {}",
                    outputFile,
                    cleanupException
            );
        }

        try {
            Files.deleteIfExists(thumbnailFile);
        } catch (IOException cleanupException) {
            originalException.addSuppressed(cleanupException);

            log.error(
                    "Failed to delete incomplete thumbnail file: {}",
                    thumbnailFile,
                    cleanupException
            );
        }
    }
}