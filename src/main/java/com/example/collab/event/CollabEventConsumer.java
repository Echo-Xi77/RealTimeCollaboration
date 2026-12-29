package com.example.collab.event;

import com.example.collab.entity.OperationLogEntity;
import com.example.collab.mapper.OperationLogMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CollabEventConsumer {

    private final ObjectMapper objectMapper;
    private final OperationLogMapper logs;
    private final EventAggregationService aggregation;

    public CollabEventConsumer(ObjectMapper objectMapper, OperationLogMapper logs,
                               EventAggregationService aggregation) {
        this.objectMapper = objectMapper;
        this.logs = logs;
        this.aggregation = aggregation;
    }

    @KafkaListener(topics = CollabEventPublisher.TOPIC)
    @Transactional
    public void consume(String payload) throws JsonProcessingException {
        CollabEvent event = objectMapper.readValue(payload, CollabEvent.class);
        if (event.eventType() == null || event.userId() == null || event.refId() == null || event.occurredAt() == null) {
            throw new IllegalArgumentException("Kafka 事件缺少必要字段");
        }
        if (logs.selectByActionAndDetail(event.eventType(), payload) == null) {
            OperationLogEntity log = new OperationLogEntity();
            log.setUserId(event.userId());
            log.setAction(event.eventType());
            log.setDetail(payload);
            logs.insert(log);
        }
        aggregation.aggregate(event);
    }
}
