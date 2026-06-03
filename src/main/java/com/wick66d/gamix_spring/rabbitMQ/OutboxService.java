package com.wick66d.gamix_spring.rabbitMQ;

import com.nimbusds.jose.shaded.gson.JsonParseException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

@Service
@AllArgsConstructor
public class OutboxService {
    private final OutboxRepository repository;
    private final ObjectMapper objectMapper;

    public void saveEvent(String aggregateType, Long aggregateId, String eventType, Object event){
        try{
            OutboxMessage message = new OutboxMessage();
            message.setAggregateType(aggregateType);
            message.setAggregateId(aggregateId);
            message.setEventType(eventType);
            message.setPayload(objectMapper.writeValueAsString(event));
            message.setCreatedAt(Instant.now());
            message.setRetryCount(0);

            repository.save(message);
        } catch (JsonParseException ex){
            throw new RuntimeException("Failed to serialize outbox event : " + ex);
        }
    }
}
