package com.wick66d.gamix_spring.rabbitMQ;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class OutboxPublisher {
    private final OutboxRepository outboxRepository;
    private final RabbitTemplate rabbitTemplate;

    @Scheduled(fixedDelay = 5000)
    public void publishPendingMessages(){
        List<OutboxMessage> messageList = outboxRepository.findTop50ByProcessedAtIsNullOrderByCreatedAtAsc();

        for(OutboxMessage message: messageList){
            try{
                String routingKey = routingKeyFor(message.getEventType());
                rabbitTemplate.convertAndSend(RabbitMqConfig.EXCHANGE, routingKey, message.getPayload());

                message.setProcessedAt(Instant.now());
                outboxRepository.save(message);
            } catch (Exception ex){
                message.setRetryCount(message.getRetryCount() + 1);
                message.setErrorMessage(ex.getMessage());
                outboxRepository.save(message);
            }
        }
    }

    private String routingKeyFor(String eventType){
        return switch(eventType){
            case "ListingCreatedEvent" -> RabbitMqConfig.LISTING_CREATED_KEY;
            case "ListingUpdatedEvent" -> RabbitMqConfig.LISTING_UPDATED_KEY;
            case "ListingDeletedEvent" -> RabbitMqConfig.LISTING_DELETED_KEY;
            default -> throw new IllegalArgumentException("Unknown event type : " + eventType);
        };
    }
}
