package com.banktransfer.processor;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    // Also declared in transfer-api: whichever service starts first creates it with 3 partitions
    @Bean
    public NewTopic transfersRequestedTopic() {
        return TopicBuilder.name(TransferListener.REQUESTED_TOPIC).partitions(3).build();
    }

    @Bean
    public NewTopic transfersProcessedTopic() {
        return TopicBuilder.name(TransferListener.PROCESSED_TOPIC).partitions(3).build();
    }

    // 3 retries, 1 second apart. After that the event is logged and skipped
    @Bean
    public DefaultErrorHandler errorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(1000, 3));
    }
}
