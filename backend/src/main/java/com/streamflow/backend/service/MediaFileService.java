package com.streamflow.backend.service;

import com.streamflow.backend.config.StorageProperties;
import com.streamflow.backend.exception.MediaFileNotFoundException;
import com.streamflow.backend.exception.StoredFileNotFoundException;
import com.streamflow.backend.kafka.MediaTranscodingJobProducer;
import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import com.streamflow.backend.media.MediaFile;
import com.streamflow.backend.media.MediaStatus;
import com.streamflow.backend.media.MediaType;
import com.streamflow.backend.repository.MediaFileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class MediaFileService {
    private static final Logger logger =
            LoggerFactory.getLogger(MediaFileService.class);

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "video/mp4",
            "video/webm",
            "audio/mpeg",
            "audio/wav",
            "audio/ogg"
    );
    private final StorageProperties storageProperties;
    private final MediaFileRepository mediaFileRepository;
    private final StorageService storageService;
    private final MediaTranscodingJobProducer mediaTranscodingJobProducer;
    private final MediaProcessingFailureService failureService;

    public MediaFileService(
            StorageProperties storageProperties,
            MediaFileRepository mediaFileRepository,
            StorageService storageService,
            MediaTranscodingJobProducer mediaTranscodingJobProducer,
            MediaProcessingFailureService failureService
    ) {
        this.storageProperties = storageProperties;
        this.mediaFileRepository = mediaFileRepository;
        this.storageService = storageService;
        this.mediaTranscodingJobProducer = mediaTranscodingJobProducer;
        this.failureService = failureService;
    }

    @Transactional
    public void startProcessing(Long mediaFileId) {
        MediaFile mediaFile = mediaFileRepository.findById(mediaFileId)
                .orElseThrow(() -> new MediaFileNotFoundException(
                        "Media file not found with id: " + mediaFileId
                ));

        mediaFile.markAsProcessing();

        MediaTranscodingJob job = new MediaTranscodingJob(
                mediaFile.getId(),
                mediaFile.getStoragePath()
        );

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            mediaTranscodingJobProducer.sendJob(job)
                                    .whenComplete((result, exception) -> {
                                        if (exception != null) {
                                            handleKafkaSendFailure(job.mediaFileId(), exception);
                                        }
                                    });
                        } catch (Exception exception) {
                            handleKafkaSendFailure(job.mediaFileId(), exception);
                        }
                    }
                }
        );
    }

    private void handleKafkaSendFailure(Long mediaFileId, Throwable exception) {
        logger.error(
                "Failed to send transcoding job to Kafka for media file {}",
                mediaFileId,
                exception
        );

        try {
            failureService.markAsFailed(mediaFileId);
        } catch (Exception failureException) {
            logger.error(
                    "Failed to update media file {} status to FAILED",
                    mediaFileId,
                    failureException
            );
        }
    }

    public MediaFile upload(MultipartFile file) throws IOException {
        validateFile(file);

        String storageFilename = storageService.store(file);

        try {
            MediaFile mediaFile = new MediaFile(
                    file.getOriginalFilename() != null
                            ? file.getOriginalFilename()
                            : "unnamed",
                    file.getContentType(),
                    file.getSize(),
                    storageFilename
            );
            return mediaFileRepository.save(mediaFile);
        } catch (RuntimeException exception) {
            try {
                storageService.delete(storageFilename);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty.");
        }
        if (file.getSize() > storageProperties.getMaxFileSize()) {
            throw new IllegalArgumentException("File exceeds the maximum allowed size.");
        }
        if (file.getContentType() == null
                || !ALLOWED_CONTENT_TYPES.contains(file.getContentType())) {
            throw new IllegalArgumentException("Unsupported file type.");
        }
    }

    public MediaFile getMediaFile(Long mediaFileId) {
        return mediaFileRepository.findById(mediaFileId)
                .orElseThrow(() -> new MediaFileNotFoundException(
                        "Media file not found with id: " + mediaFileId
                ));
    }

    public List<MediaFile> getAllMediaFiles() {
        return mediaFileRepository.findAll();
    }

    public List<MediaFile> getMediaFilesByType(MediaType mediaType) {
        String contentTypePrefix = switch (mediaType) {
            case VIDEO -> "video/";
            case AUDIO -> "audio/";
        };

        return mediaFileRepository.findAllByContentTypeStartingWith(contentTypePrefix);
    }

    public Path getFilePath(Long mediaFileId) {
        MediaFile mediaFile = mediaFileRepository.findById(mediaFileId)
                .orElseThrow(() -> new MediaFileNotFoundException(
                        "Media file not found with id: " + mediaFileId
                ));

        return storageService.load(mediaFile.getStoragePath());
    }

    public Path getThumbnailFilePath(Long id) {
        MediaFile mediaFile = mediaFileRepository.findById(id)
                .orElseThrow(() -> new MediaFileNotFoundException(
                        "Media file not found with id: " + id
                ));

        if (mediaFile.getThumbnailPath() == null) {
            throw new StoredFileNotFoundException("Thumbnail not found for media file: " + id);
        }
        return storageService.load(mediaFile.getThumbnailPath());
    }

    @Transactional
    public void completeProcessing(
            Long id,
            Path outputFile,
            Path thumbnailFile,
            MediaType mediaType
    ) throws IOException {
        MediaFile mediaFile = mediaFileRepository.findById(id)
                .orElseThrow(() -> new MediaFileNotFoundException(
                        "Media file not found with id: " + id
                ));

        String contentType = switch (mediaType) {
            case VIDEO -> "video/mp4";
            case AUDIO -> "audio/mp4";
        };

        String thumbnailPath = thumbnailFile != null
                ? thumbnailFile.getFileName().toString()
                : null;

        mediaFile.updateAfterTranscoding(
                outputFile.getFileName().toString(),
                contentType,
                Files.size(outputFile),
                outputFile.getFileName().toString(),
                thumbnailPath
        );

        mediaFile.markAsCompleted();
    }

    @Transactional
    public void failProcessing(Long id) {
        MediaFile mediaFile = mediaFileRepository.findById(id)
                .orElseThrow(() -> new MediaFileNotFoundException(
                        "Media file not found with id: " + id
                ));

        mediaFile.markAsFailed();
    }

    @Transactional
    public boolean refreshWorkerHeartbeat(Long mediaFileId) {
        int updatedRows = mediaFileRepository.updateWorkerHeartbeatIfMediaFileIsProcessing(
                mediaFileId,
                MediaStatus.PROCESSING,
                LocalDateTime.now()
        );

        return updatedRows == 1;
    }
}