package com.wick66d.gamix_spring.search_service.consumers;

import com.wick66d.gamix_spring.events.ListingDeletedEvent;
import com.wick66d.gamix_spring.events.PlatformDeletedEvent;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListingRepository;
import com.wick66d.gamix_spring.search_service.searchPlatform.SearchPlatformRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlatformDeletedConsumer {
    public final SearchPlatformRepository repository;
    @RabbitListener(queues = RabbitMqConfig.PLATFORM_DELETED_QUEUE)
    public void handle(PlatformDeletedEvent event){
        repository.deleteById(event.id());
    }
}
