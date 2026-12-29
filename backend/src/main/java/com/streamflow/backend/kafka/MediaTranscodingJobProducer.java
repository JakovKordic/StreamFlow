package com.streamflow.backend.kafka;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
public class MediaTranscodingJobProducer {
    private static final String TOPIC = "media-transcoding-jobs";

    private final KafkaTemplate<String, MediaTranscodingJob> kafkaTemplate;

    public MediaTranscodingJobProducer(
            KafkaTemplate<String, MediaTranscodingJob> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, MediaTranscodingJob>> sendJob(
            MediaTranscodingJob job) {
        return kafkaTemplate.send(TOPIC, job.mediaFileId().toString(), job);
    }
}