package com.example.collab.config;

import com.example.collab.event.CollabEventPublisher;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic collabEventsTopic() {
        return TopicBuilder.name(CollabEventPublisher.TOPIC).partitions(1).replicas(1).build();
    }
}
