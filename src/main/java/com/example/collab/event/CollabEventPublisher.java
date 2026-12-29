package com.example.collab.event;

import com.example.collab.common.AfterCommit;
import com.example.collab.entity.OperationLogEntity;
import com.example.collab.mapper.OperationLogMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Component
public class CollabEventPublisher {

    public static final String TOPIC = "collab-events";
    private static final Logger LOG = LoggerFactory.getLogger(CollabEventPublisher.class);
    private final KafkaTemplate<String, String> template;
    private final ObjectMapper objectMapper;
    private final OperationLogMapper operationLogs;

    public CollabEventPublisher(KafkaTemplate<String, String> template, ObjectMapper objectMapper,
                                OperationLogMapper operationLogs) {
        this.template = template;
        this.objectMapper = objectMapper;
        this.operationLogs = operationLogs;
    }

    public void publish(String type, Long userId, Long teamId, Long refId) {
        CollabEvent event = new CollabEvent(type, userId, teamId, refId, LocalDateTime.now());
        AfterCommit.run(() -> send(event));
    }

    private void send(CollabEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            String key = event.teamId() == null ? "login-" + event.userId() : event.teamId().toString();
            template.send(TOPIC, key, payload)
                    .orTimeout(1200, TimeUnit.MILLISECONDS)
                    .whenComplete((result, exception) -> {
                        if (exception != null) {
                            LOG.warn("Kafka 事件发送失败 type={} refId={}", event.eventType(), event.refId(), exception);
                            writeFallbackLog(event, payload);
                        }
                    });
        } catch (JsonProcessingException | RuntimeException exception) {
            LOG.warn("Kafka 事件发送失败 type={} refId={}", event.eventType(), event.refId(), exception);
            try {
                writeFallbackLog(event, objectMapper.writeValueAsString(event));
            } catch (JsonProcessingException ignored) {
                LOG.warn("操作日志降级写入失败 type={} refId={}", event.eventType(), event.refId(), ignored);
            }
        }
    }

    private void writeFallbackLog(CollabEvent event, String payload) {
        try {
            OperationLogEntity existing = operationLogs.selectByActionAndDetail(event.eventType(), payload);
            if (existing != null) {
                return;
            }
            OperationLogEntity log = new OperationLogEntity();
            log.setUserId(event.userId());
            log.setAction(event.eventType());
            log.setDetail(payload);
            operationLogs.insert(log);
        } catch (RuntimeException exception) {
            LOG.warn("操作日志降级写入失败 type={} refId={}", event.eventType(), event.refId(), exception);
        }
    }
}
