
package com.streamflow.backend.kafka;

import com.streamflow.backend.service.MediaFileService;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.support.SendResult;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.argThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import java.io.IOException;
import com.streamflow.backend.exception.InvalidMediaFileException;

@ActiveProfiles("test")
@SpringBootTest
class MediaTranscodingJobProducerIntegrationTest {

    private static final String TOPIC = "media-transcoding-jobs";

    @MockitoSpyBean
    private MediaTranscodingJobHandler handler;
    @MockitoSpyBean
    private MediaFileService mediaFileService;

    @Autowired
    private MediaTranscodingJobProducer producer;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldSendTranscodingJobToKafka() throws Exception {
        MediaTranscodingJob job = new MediaTranscodingJob(
                42L,
                "uploads/abc123"
        );

        String groupId = "integration-test-" + UUID.randomUUID();

        Map<String, Object> consumerProperties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092",
                ConsumerConfig.GROUP_ID_CONFIG, groupId,
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest",
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false,
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class
        );

        try (Consumer<String, String> consumer =
                     new KafkaConsumer<>(consumerProperties)) {

            consumer.subscribe(java.util.List.of(TOPIC));

            consumer.poll(Duration.ofSeconds(1));

            doNothing().when(handler).handle(any(MediaTranscodingJob.class));

            CompletableFuture<SendResult<String, MediaTranscodingJob>> sendResult =
                    producer.sendJob(job);

            sendResult.get();

            ConsumerRecord<String, String> receivedRecord = null;
            long deadline = System.currentTimeMillis() + 10_000;

            while (receivedRecord == null
                    && System.currentTimeMillis() < deadline) {

                var records = consumer.poll(Duration.ofMillis(500));

                for (ConsumerRecord<String, String> record : records) {
                    if ("42".equals(record.key())) {
                        receivedRecord = record;
                        break;
                    }
                }
            }

            assertNotNull(receivedRecord, "Kafka message was not received.");
            assertEquals("42", receivedRecord.key());

            JsonNode json = objectMapper.readTree(receivedRecord.value());

            assertEquals(42L, json.get("mediaFileId").asLong());
            assertEquals("uploads/abc123", json.get("storagePath").asString());
        }
    }

    @Test
    void shouldSendJobThroughKafkaToConsumer() throws Exception {
        String storagePath = "uploads/integration-test-video-" + UUID.randomUUID();

        MediaTranscodingJob job = new MediaTranscodingJob(
                987654321L,
                storagePath
        );

        doNothing().when(handler).handle(any(MediaTranscodingJob.class));

        producer.sendJob(job).get();

        verify(handler, timeout(10_000)).handle(
                argThat(receivedJob ->
                        receivedJob.mediaFileId().equals(987654321L)
                                && receivedJob.storagePath().equals(storagePath)
                )
        );
    }

    @Test
    void shouldSendFailedJobToDeadLetterTopic() throws Exception {
        String storagePath = "uploads/invalid-video-" + UUID.randomUUID();

        MediaTranscodingJob job = new MediaTranscodingJob(
                987654322L,
                storagePath
        );

        doThrow(new IOException("Simulated processing failure"))
                .when(handler)
                .handle(any(MediaTranscodingJob.class));

        doNothing().when(mediaFileService).failProcessing(job.mediaFileId());

        String groupId = "dlt-test-" + UUID.randomUUID();

        Map<String, Object> consumerProperties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092",
                ConsumerConfig.GROUP_ID_CONFIG, groupId,
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false,
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class
        );

        try (Consumer<String, String> consumer =
                     new KafkaConsumer<>(consumerProperties)) {

            consumer.subscribe(java.util.List.of("media-processing-dlq"));

            consumer.poll(Duration.ofSeconds(1));

            producer.sendJob(job).get();

            ConsumerRecord<String, String> receivedRecord = null;
            long deadline = System.currentTimeMillis() + 15_000;

            while (receivedRecord == null
                    && System.currentTimeMillis() < deadline) {

                var records = consumer.poll(Duration.ofMillis(500));

                for (ConsumerRecord<String, String> record : records) {
                    if (String.valueOf(job.mediaFileId()).equals(record.key())) {
                        receivedRecord = record;
                        break;
                    }
                }
            }

            assertNotNull(receivedRecord, "Failed job was not sent to DLT.");

            assertEquals(
                    String.valueOf(job.mediaFileId()),
                    receivedRecord.key()
            );

            JsonNode json = objectMapper.readTree(receivedRecord.value());

            assertEquals(job.mediaFileId(), json.get("mediaFileId").asLong());
            assertEquals(storagePath, json.get("storagePath").asString());

            verify(handler, timeout(10_000).times(3)).handle(
                    argThat(receivedJob ->
                            receivedJob.mediaFileId().equals(job.mediaFileId())
                                    && receivedJob.storagePath().equals(job.storagePath())
                    )
            );
            verify(mediaFileService, timeout(10_000).times(1))
                    .failProcessing(job.mediaFileId());
        }
    }

    @Test
    void shouldSendInvalidMediaFileDirectlyToDeadLetterTopic() throws Exception {
        String storagePath = "uploads/invalid-format-" + UUID.randomUUID();

        MediaTranscodingJob job = new MediaTranscodingJob(
                987654323L,
                storagePath
        );

        doNothing().when(mediaFileService).failProcessing(job.mediaFileId());

        doThrow(new InvalidMediaFileException("Invalid video format"))
                .when(handler)
                .handle(any(MediaTranscodingJob.class));

        String groupId = "invalid-media-dlt-test-" + UUID.randomUUID();

        Map<String, Object> consumerProperties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092",
                ConsumerConfig.GROUP_ID_CONFIG, groupId,
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false,
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class
        );

        try (Consumer<String, String> consumer =
                     new KafkaConsumer<>(consumerProperties)) {

            consumer.subscribe(java.util.List.of("media-processing-dlq"));

            consumer.poll(Duration.ofSeconds(1));

            producer.sendJob(job).get();

            ConsumerRecord<String, String> receivedRecord = null;
            long deadline = System.currentTimeMillis() + 15_000;

            while (receivedRecord == null
                    && System.currentTimeMillis() < deadline) {

                var records = consumer.poll(Duration.ofMillis(500));

                for (ConsumerRecord<String, String> record : records) {
                    if (String.valueOf(job.mediaFileId()).equals(record.key())) {
                        receivedRecord = record;
                        break;
                    }
                }
            }

            assertNotNull(receivedRecord, "Invalid media job was not sent to DLT.");

            assertEquals(
                    String.valueOf(job.mediaFileId()),
                    receivedRecord.key()
            );

            JsonNode json = objectMapper.readTree(receivedRecord.value());

            assertEquals(job.mediaFileId(), json.get("mediaFileId").asLong());
            assertEquals(storagePath, json.get("storagePath").asString());

            verify(handler, timeout(10_000).times(1)).handle(
                    argThat(receivedJob ->
                            receivedJob.mediaFileId().equals(job.mediaFileId())
                                    && receivedJob.storagePath().equals(job.storagePath())
                    )
            );

            verify(mediaFileService, timeout(10_000).times(1))
                    .failProcessing(job.mediaFileId());
        }
    }
}
