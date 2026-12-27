package com.streamflow.backend.dto;

import com.streamflow.backend.media.MediaStatus;
import java.time.LocalDateTime;

public record MediaFileResponse(
        Long id,
        String filename,
        String contentType,
        Long fileSize,
        MediaStatus mediaStatus,
        LocalDateTime createdAt
) {
}