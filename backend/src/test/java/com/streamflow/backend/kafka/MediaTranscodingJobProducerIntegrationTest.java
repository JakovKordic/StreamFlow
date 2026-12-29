
package com.streamflow.backend.kafka;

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

@SpringBootTest
class MediaTranscodingJobProducerIntegrationTest {

    private static final String TOPIC = "media-transcoding-jobs";

    @MockitoSpyBean
    private MediaTranscodingJobHandler handler;

    @Autowired
    private MediaTranscodingJobProducer producer;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldSendTranscodingJobToKafka() throws Exception {
        // Arrange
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

            // Wait until the consumer is assigned a partition.
            consumer.poll(Duration.ofSeconds(1));

            // Act
            CompletableFuture<SendResult<String, MediaTranscodingJob>> sendResult =
                    producer.sendJob(job);

            // Wait for Kafka to acknowledge the message.
            // This requires sendJob() to return the Kafka send future.
            sendResult.get();

            // Assert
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
        MediaTranscodingJob job = new MediaTranscodingJob(
                100L,
                "uploads/integration-test-video"
        );

        producer.sendJob(job).get();

        verify(handler, timeout(10_000)).handle(
                argThat(receivedJob ->
                        receivedJob.mediaFileId().equals(100L)
                                && receivedJob.storagePath().equals(
                                "uploads/integration-test-video"
                        )
                )
        );
    }
}
