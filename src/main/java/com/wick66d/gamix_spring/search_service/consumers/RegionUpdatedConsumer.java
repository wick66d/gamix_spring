package com.wick66d.gamix_spring.search_service.consumers;

import com.wick66d.gamix_spring.events.ListingUpdatedEvent;
import com.wick66d.gamix_spring.events.RegionUpdatedEvent;
import com.wick66d.gamix_spring.exception.ListingNotFoundException;
import com.wick66d.gamix_spring.exception.RegionNotSupportedException;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import com.wick66d.gamix_spring.search_service.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListing;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListingRepository;
import com.wick66d.gamix_spring.search_service.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.search_service.searchRegion.SearchRegionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RegionUpdatedConsumer {
    private final SearchRegionRepository repository;
    private final SearchEventMapper mapper;
    @RabbitListener(queues = RabbitMqConfig.REGION_UPDATED_QUEUE)
    public void handle(RegionUpdatedEvent event){
        SearchRegion region = repository.findById(event.id()).orElseThrow(() -> new RegionNotSupportedException("Region to update search not found"));
        mapper.updateSearchRegion(event, region);

        repository.save(region);
    }
}
