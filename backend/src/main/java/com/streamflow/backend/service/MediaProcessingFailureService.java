package com.streamflow.backend.service;

import com.streamflow.backend.exception.MediaFileNotFoundException;
import com.streamflow.backend.media.MediaFile;
import com.streamflow.backend.media.MediaStatus;
import com.streamflow.backend.repository.MediaFileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MediaProcessingFailureService {

    private final MediaFileRepository mediaFileRepository;

    public MediaProcessingFailureService(MediaFileRepository mediaFileRepository) {
        this.mediaFileRepository = mediaFileRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markAsFailed(Long id) {
        int updatedRows = mediaFileRepository.updateStatusIfCurrentStatusMatches(
                id,
                MediaStatus.PROCESSING,
                MediaStatus.FAILED
        );

        if (updatedRows == 0 && !mediaFileRepository.existsById(id)) {
            throw new MediaFileNotFoundException(
                    "Media file not found with id: " + id
            );
        }
    }
}