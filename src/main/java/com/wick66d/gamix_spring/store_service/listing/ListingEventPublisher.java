package com.wick66d.gamix_spring.store_service.listing;

import com.wick66d.gamix_spring.events.ListingCreatedEvent;
import com.wick66d.gamix_spring.events.ListingDeletedEvent;
import com.wick66d.gamix_spring.events.ListingUpdatedEvent;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ListingEventPublisher {
    private final RabbitTemplate rabbitTemplate;

    public void publishListingCreated(ListingCreatedEvent event){
        rabbitTemplate.convertAndSend(RabbitMqConfig.EXCHANGE, RabbitMqConfig.LISTING_CREATED_KEY, event);
    }

    public void publishListingUpdated(ListingUpdatedEvent event){
        rabbitTemplate.convertAndSend(RabbitMqConfig.EXCHANGE, RabbitMqConfig.LISTING_UPDATED_KEY, event);
    }

    public void publishListingDeleted(ListingDeletedEvent event){
        rabbitTemplate.convertAndSend(RabbitMqConfig.EXCHANGE, RabbitMqConfig.LISTING_DELETED_KEY, event);
    }
}
