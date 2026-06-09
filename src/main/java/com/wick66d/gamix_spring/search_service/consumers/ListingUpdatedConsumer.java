package com.wick66d.gamix_spring.search_service.consumers;

import com.wick66d.gamix_spring.events.ListingUpdatedEvent;
import com.wick66d.gamix_spring.exception.ListingNotFoundException;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import com.wick66d.gamix_spring.search_service.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListing;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListingUpdatedConsumer {
    private final SearchListingRepository repository;
    private final SearchEventMapper mapper;
    @RabbitListener(queues = RabbitMqConfig.LISTING_UPDATED_QUEUE)
    public void handle(ListingUpdatedEvent event){
        SearchListing listing = repository.findById(event.id()).orElseThrow(() -> new ListingNotFoundException("Listing to update search not found"));
        mapper.updateSearchListing(event, listing);

        repository.save(listing);
    }
}
