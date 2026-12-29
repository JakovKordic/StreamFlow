package com.streamflow.backend.kafka;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MediaTranscodingJobProducerTest {

    @Mock
    private KafkaTemplate<String, MediaTranscodingJob> kafkaTemplate;

    @InjectMocks
    private MediaTranscodingJobProducer producer;

    @Test
    void shouldSendJobToKafka() {
        MediaTranscodingJob job = new MediaTranscodingJob(42L, "uploads/abc123");

        producer.sendJob(job);

        verify(kafkaTemplate).send("media-transcoding-jobs", "42", job);
    }
}