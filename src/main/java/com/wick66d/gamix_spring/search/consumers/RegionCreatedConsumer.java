package com.wick66d.gamix_spring.search.consumers;

import com.wick66d.gamix_spring.events.RegionCreatedEvent;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import com.wick66d.gamix_spring.search.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegionRepository;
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