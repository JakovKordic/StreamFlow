package com.streamflow.backend.kafka.dto;

public record MediaTranscodingJob(
        Long mediaFileId,
        String storagePath
) {

}
