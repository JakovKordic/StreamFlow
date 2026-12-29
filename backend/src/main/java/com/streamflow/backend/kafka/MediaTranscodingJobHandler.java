package com.streamflow.backend.kafka;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class MediaTranscodingJobHandler {

    private static final Logger log =
            LoggerFactory.getLogger(MediaTranscodingJobHandler.class);

    public void handle(MediaTranscodingJob job) {
        log.info("Processing media file with id: {}", job.mediaFileId());
    }
}