package com.streamflow.backend.kafka;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import com.streamflow.backend.media.MediaMetadata;
import com.streamflow.backend.service.FfmpegService;
import com.streamflow.backend.service.FfprobeService;
import com.streamflow.backend.service.MediaFileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;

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

        Path outputFile = inputFile.resolveSibling(
                baseName + "-transcoded.mp4"
        );

        MediaMetadata metadata;
        try {
            ffmpegService.transcode(inputFile, outputFile);
            metadata = ffprobeService.probeMetadata(outputFile);
            mediaFileService.completeProcessing(job.mediaFileId(), outputFile);

            log.info(
                    "Successfully transcoded media file {}: {}x{}, codec={}, duration={}s",
                    job.mediaFileId(),
                    metadata.width(),
                    metadata.height(),
                    metadata.codecName(),
                    metadata.duration()
            );
        } catch (IOException e) {
            mediaFileService.failProcessing(job.mediaFileId());
            throw e;
        } catch (InterruptedException e) {
            mediaFileService.failProcessing(job.mediaFileId());
            Thread.currentThread().interrupt();
            throw e;
        }
    }
}