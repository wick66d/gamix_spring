package com.wick66d.gamix_spring.search.consumers;

import com.wick66d.gamix_spring.events.RegionDeletedEvent;
import com.wick66d.gamix_spring.rabbitMQ.RabbitMqConfig;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RegionDeletedConsumer {
    public final SearchRegionRepository repository;
    @RabbitListener(queues = RabbitMqConfig.REGION_DELETED_QUEUE)
    public void handle(RegionDeletedEvent event){
        repository.deleteById(event.id());
    }
}
