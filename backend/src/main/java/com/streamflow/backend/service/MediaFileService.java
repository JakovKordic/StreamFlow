package com.streamflow.backend.service;

import com.streamflow.backend.exception.MediaFileNotFoundException;
import com.streamflow.backend.repository.MediaFileRepository;
import com.streamflow.backend.media.MediaFile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MediaFileService {
    private final MediaFileRepository mediaFileRepository;

    public MediaFileService(MediaFileRepository mediaFileRepository) {
        this.mediaFileRepository = mediaFileRepository;
    }

    @Transactional
    public void startProcessing(Long mediaFileId) {
        MediaFile mediaFile = mediaFileRepository.findById(mediaFileId)
                .orElseThrow(() -> new MediaFileNotFoundException(
                        "Media file not found with id: " + mediaFileId
                ));
        mediaFile.markAsProcessing();
    }
}