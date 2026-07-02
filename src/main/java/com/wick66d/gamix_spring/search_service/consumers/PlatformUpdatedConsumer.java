package com.wick66d.gamix_spring.search_service.consumers;

import com.wick66d.gamix_spring.events.PlatformUpdatedEvent;
import com.wick66d.gamix_spring.events.RegionUpdatedEvent;
import com.wick66d.gamix_spring.exception.PlatformNotSupportedException;
import com.wick66d.gamix_spring.exception.RegionNotSupportedException;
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
public class PlatformUpdatedConsumer {
    private final SearchPlatformRepository repository;
    private final SearchEventMapper mapper;
    @RabbitListener(queues = RabbitMqConfig.PLATFORM_UPDATED_QUEUE)
    public void handle(PlatformUpdatedEvent event){
        SearchPlatform platform = repository.findById(event.id()).orElseThrow(() -> new PlatformNotSupportedException("Platform to update search not found"));
        mapper.updateSearchPlatform(event, platform);

        repository.save(platform);
    }
}
