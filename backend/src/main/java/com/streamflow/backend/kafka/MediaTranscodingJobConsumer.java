package com.streamflow.backend.kafka;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class MediaTranscodingJobConsumer {

    private final MediaTranscodingJobHandler handler;

    public MediaTranscodingJobConsumer(MediaTranscodingJobHandler handler) {
        this.handler = handler;
    }

    @KafkaListener(
            topics = "media-transcoding-jobs",
            groupId = "media-transcoding-workers"
    )
    public void consume(MediaTranscodingJob job) throws IOException, InterruptedException {
        handler.handle(job);
    }
}