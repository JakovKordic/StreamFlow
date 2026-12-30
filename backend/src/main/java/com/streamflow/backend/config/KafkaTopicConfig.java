
package com.streamflow.backend.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import org.apache.kafka.common.TopicPartition;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import com.streamflow.backend.exception.InvalidMediaFileException;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic mediaTranscodingJobsTopic() {
        return TopicBuilder.name("media-transcoding-jobs")
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic mediaProcessingDlqTopic() {
        return TopicBuilder.name("media-processing-dlq")
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<String, MediaTranscodingJob> kafkaTemplate
    ) {
        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) ->
                                new TopicPartition("media-processing-dlq", 0)
                );

        FixedBackOff backOff = new FixedBackOff(2000L, 2L);

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(recoverer, backOff);

        errorHandler.addNotRetryableExceptions(InvalidMediaFileException.class);

        return errorHandler;
    }
}
