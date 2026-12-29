package com.streamflow.backend.kafka;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class MediaTranscodingJobProducer {
    private static final String TOPIC = "media-transcoding-jobs";

    private final KafkaTemplate<String, MediaTranscodingJob> kafkaTemplate;

    public MediaTranscodingJobProducer(
            KafkaTemplate<String, MediaTranscodingJob> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendJob(MediaTranscodingJob job) {
        kafkaTemplate.send(TOPIC, job.mediaFileId().toString(), job);
    }
}