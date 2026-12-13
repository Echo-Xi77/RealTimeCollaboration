package com.example.collab.event;

import com.example.collab.common.AfterCommit;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

@Component
public class CollabEventPublisher {

    public static final String TOPIC = "collab-events";
    private static final Logger LOG = LoggerFactory.getLogger(CollabEventPublisher.class);
    private final KafkaTemplate<String, String> template;
    private final ObjectMapper objectMapper;

    public CollabEventPublisher(KafkaTemplate<String, String> template, ObjectMapper objectMapper) {
        this.template = template;
        this.objectMapper = objectMapper;
    }

    public void publish(String type, Long userId, Long teamId, Long refId) {
        CollabEvent event = new CollabEvent(type, userId, teamId, refId, LocalDateTime.now());
        AfterCommit.run(() -> send(event));
    }

    private void send(CollabEvent event) {
        try {
            String key = event.teamId() == null ? "login-" + event.userId() : event.teamId().toString();
            template.send(TOPIC, key, objectMapper.writeValueAsString(event))
                    .whenComplete((result, exception) -> {
                        if (exception != null) {
                            LOG.warn("Kafka 事件发送失败 type={} refId={}", event.eventType(), event.refId(), exception);
                        }
                    });
        } catch (JsonProcessingException | RuntimeException exception) {
            LOG.warn("Kafka 事件发送失败 type={} refId={}", event.eventType(), event.refId(), exception);
        }
    }
}
