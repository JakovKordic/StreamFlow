
package com.streamflow.backend.service;

import com.streamflow.backend.media.MediaFile;
import com.streamflow.backend.media.MediaStatus;
import com.streamflow.backend.repository.MediaFileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class StaleMediaProcessingService {

    private static final Logger log =
            LoggerFactory.getLogger(StaleMediaProcessingService.class);

    private static final long HEARTBEAT_TIMEOUT_MINUTES = 2;

    private final MediaFileRepository mediaFileRepository;
    private final StorageService storageService;

    public StaleMediaProcessingService(
            MediaFileRepository mediaFileRepository,
            StorageService storageService
    ) {
        this.mediaFileRepository = mediaFileRepository;
        this.storageService = storageService;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void checkForStaleProcessingFiles() {
        List<MediaFile> staleFiles = findStaleProcessingFiles();

        if (staleFiles.isEmpty()) {
            return;
        }

        log.warn("Found {} stale media processing records.", staleFiles.size());

        LocalDateTime heartbeatCutoff =
                LocalDateTime.now().minusMinutes(HEARTBEAT_TIMEOUT_MINUTES);

        for (MediaFile staleMediaFile : staleFiles) {
            int updatedRows =
                    mediaFileRepository.markAsFailedIfWorkerHeartbeatExpired(
                            staleMediaFile.getId(),
                            MediaStatus.PROCESSING,
                            MediaStatus.FAILED,
                            heartbeatCutoff
                    );

            if (updatedRows == 1) {
                log.warn(
                        "Marked stale media file {} as FAILED.",
                        staleMediaFile.getId()
                );

                cleanupIncompleteOutputFiles(staleMediaFile);
            }
        }
    }

    public List<MediaFile> findStaleProcessingFiles() {
        LocalDateTime heartbeatCutoff =
                LocalDateTime.now().minusMinutes(HEARTBEAT_TIMEOUT_MINUTES);

        return mediaFileRepository
                .findAllByMediaStatusAndWorkerLastHeartbeatAtBefore(
                        MediaStatus.PROCESSING,
                        heartbeatCutoff
                );
    }

    private void cleanupIncompleteOutputFiles(MediaFile staleMediaFile) {
        String storedFileName = Path.of(
                staleMediaFile.getStoragePath()
        ).getFileName().toString();

        boolean isVideo = staleMediaFile.getContentType().startsWith("video/");

        String outputExtension = isVideo ? ".mp4" : ".m4a";

        String transcodedFileName =
                storedFileName + "-transcoded" + outputExtension;

        deleteIncompleteFile(transcodedFileName);

        if (isVideo) {
            String thumbnailFileName =
                    storedFileName + "-thumbnail.jpg";

            deleteIncompleteFile(thumbnailFileName);
        }
    }

    private void deleteIncompleteFile(String fileName) {
        try {
            storageService.delete(fileName);

            log.info("Deleted incomplete processing file: {}", fileName);

        } catch (IOException exception) {
            log.error(
                    "Failed to delete incomplete processing file: {}",
                    fileName,
                    exception
            );
        }
    }
}
