package com.wick66d.gamix_spring.search_service.consumers;

import com.wick66d.gamix_spring.events.PlatformCreatedEvent;
import com.wick66d.gamix_spring.events.RegionCreatedEvent;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import com.wick66d.gamix_spring.search_service.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.search_service.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search_service.searchPlatform.SearchPlatformRepository;
import com.wick66d.gamix_spring.search_service.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.search_service.searchRegion.SearchRegionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RegionCreatedConsumer {
    private final SearchRegionRepository regionRepository;
    private final SearchEventMapper eventMapper;
    @RabbitListener(queues = RabbitMqConfig.REGION_CREATED_QUEUE)
    public void handle(RegionCreatedEvent event){
        SearchRegion region = eventMapper.toSearchRegion(event);
        regionRepository.save(region);
    }
}