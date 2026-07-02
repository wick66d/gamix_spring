package com.wick66d.gamix_spring.search_service.consumers;

import com.wick66d.gamix_spring.events.ListingCreatedEvent;
import com.wick66d.gamix_spring.events.PlatformCreatedEvent;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import com.wick66d.gamix_spring.search_service.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListing;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListingRepository;
import com.wick66d.gamix_spring.search_service.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search_service.searchPlatform.SearchPlatformRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlatformCreatedConsumer {
    private final SearchPlatformRepository platformRepository;
    private final SearchEventMapper eventMapper;
    @RabbitListener(queues = RabbitMqConfig.PLATFORM_CREATED_QUEUE)
    public void handle(PlatformCreatedEvent event){
        SearchPlatform platform = eventMapper.toSearchPlatform(event);
        platformRepository.save(platform);
    }
}
