package com.wick66d.gamix_spring.search_service.consumers;

import com.wick66d.gamix_spring.events.ListingDeletedEvent;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListingDeletedConsumer {
    public final SearchListingRepository repository;
    @RabbitListener(queues = RabbitMqConfig.LISTING_DELETED_QUEUE)
    public void handle(ListingDeletedEvent event){
        repository.deleteById(event.id());
    }
}
