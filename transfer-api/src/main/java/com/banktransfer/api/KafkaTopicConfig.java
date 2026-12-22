package com.banktransfer.api;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    // Spring creates the topic on startup if it does not exist
    @Bean
    public NewTopic transfersRequestedTopic() {
        return TopicBuilder.name(TransferPublisher.TOPIC).partitions(3).build();
    }
}
