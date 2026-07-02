package com.wick66d.gamix_spring.search_service.consumers;

import com.wick66d.gamix_spring.events.ListingDeletedEvent;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ListingDeletedConsumer {
    private final SearchListingRepository repository;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMqConfig.LISTING_DELETED_QUEUE)
    public void handle(String payload){
        ListingDeletedEvent event = objectMapper.readValue(payload, ListingDeletedEvent.class);
        repository.deleteById(event.id());
    }
}
