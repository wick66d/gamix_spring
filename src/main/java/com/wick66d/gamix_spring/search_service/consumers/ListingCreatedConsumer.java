package com.wick66d.gamix_spring.search_service.consumers;

import com.wick66d.gamix_spring.events.ListingCreatedEvent;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import com.wick66d.gamix_spring.search_service.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListing;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ListingCreatedConsumer {
    private final SearchListingRepository repository;
    private final SearchEventMapper eventMapper;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMqConfig.LISTING_CREATED_QUEUE)
    public void handle(String payload){
        ListingCreatedEvent event = objectMapper.readValue(payload, ListingCreatedEvent.class);

        SearchListing searchListing = eventMapper.toSearchListing(event);
        repository.save(searchListing);
    }
}
