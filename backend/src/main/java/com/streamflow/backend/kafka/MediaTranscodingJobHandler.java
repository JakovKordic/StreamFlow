
package com.streamflow.backend.kafka;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import com.streamflow.backend.media.MediaMetadata;
import com.streamflow.backend.media.MediaType;
import com.streamflow.backend.service.FfmpegService;
import com.streamflow.backend.service.FfprobeService;
import com.streamflow.backend.service.MediaFileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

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

    public void handle(MediaTranscodingJob job)
            throws IOException, InterruptedException {

        ScheduledExecutorService workerHeartbeatExecutor =
                Executors.newSingleThreadScheduledExecutor();

        ScheduledFuture<?> workerHeartbeatTask = null;

        try {
            boolean heartbeatUpdated =
                    mediaFileService.refreshWorkerHeartbeat(job.mediaFileId());

            if (!heartbeatUpdated) {
                throw new IllegalStateException(
                        "Cannot start processing because media file is no longer PROCESSING."
                );
            }

            workerHeartbeatTask =
                    scheduleWorkerHeartbeat(job, workerHeartbeatExecutor);

            processMediaFile(job);
        } finally {
            if (workerHeartbeatTask != null) {
                workerHeartbeatTask.cancel(true);
            }

            workerHeartbeatExecutor.shutdownNow();
        }
    }

    private ScheduledFuture<?> scheduleWorkerHeartbeat(
            MediaTranscodingJob job,
            ScheduledExecutorService workerHeartbeatExecutor
    ) {
        return workerHeartbeatExecutor.scheduleAtFixedRate(
                () -> {
                    try {
                        boolean heartbeatUpdated =
                                mediaFileService.refreshWorkerHeartbeat(
                                        job.mediaFileId()
                                );

                        if (!heartbeatUpdated) {
                            log.warn(
                                    "Worker heartbeat was not updated for media file {}. "
                                            + "The media file may no longer be PROCESSING.",
                                    job.mediaFileId()
                            );
                        }

                    } catch (RuntimeException exception) {
                        log.error(
                                "Worker failed to refresh heartbeat for media file {}",
                                job.mediaFileId(),
                                exception
                        );
                    }
                },
                30,
                30,
                TimeUnit.SECONDS
        );
    }

    private void processMediaFile(MediaTranscodingJob job)
            throws IOException, InterruptedException {

        Path inputFile = mediaFileService.getFilePath(job.mediaFileId());

        MediaMetadata inputMetadata =
                ffprobeService.probeMetadata(inputFile);

        MediaType mediaType = inputMetadata.mediaType();

        String baseName = getBaseName(inputFile);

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

        try {
            transcodeMediaFile(
                    inputFile,
                    outputFile,
                    thumbnailFile,
                    mediaType
            );

            MediaMetadata outputMetadata =
                    ffprobeService.probeMetadata(outputFile);

            mediaFileService.completeProcessing(
                    job.mediaFileId(),
                    outputFile,
                    mediaType == MediaType.VIDEO ? thumbnailFile : null,
                    mediaType
            );

            log.info(
                    "Successfully transcoded media file {}: type={}, videoCodec={}, audioCodec={}, resolution={}x{}, duration={}s",
                    job.mediaFileId(),
                    outputMetadata.mediaType(),
                    outputMetadata.videoCodec(),
                    outputMetadata.audioCodec(),
                    outputMetadata.width(),
                    outputMetadata.height(),
                    outputMetadata.duration()
            );

        } catch (IOException | InterruptedException | RuntimeException exception) {
            cleanupFailedOutput(outputFile, thumbnailFile, exception);

            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            throw exception;
        }
    }

    private String getBaseName(Path inputFile) {
        String fileName = inputFile.getFileName().toString();

        int extensionIndex = fileName.lastIndexOf('.');

        return extensionIndex > 0
                ? fileName.substring(0, extensionIndex)
                : fileName;
    }

    private void transcodeMediaFile(
            Path inputFile,
            Path outputFile,
            Path thumbnailFile,
            MediaType mediaType
    ) throws IOException, InterruptedException {

        if (mediaType == MediaType.VIDEO) {
            ffmpegService.transcode(inputFile, outputFile);
            ffmpegService.generateThumbnail(outputFile, thumbnailFile);
        } else {
            ffmpegService.transcodeAudio(inputFile, outputFile);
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
