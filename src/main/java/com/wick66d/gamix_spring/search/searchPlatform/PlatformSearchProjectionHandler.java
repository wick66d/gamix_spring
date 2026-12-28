package com.wick66d.gamix_spring.search.searchPlatform;

import com.wick66d.gamix_spring.search.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.store.events.*;
import jakarta.transaction.Transactional;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class PlatformSearchProjectionHandler {
    private final SearchPlatformRepository repository;
    private final SearchEventMapper searchEventMapper;

    PlatformSearchProjectionHandler(SearchPlatformRepository repository, SearchEventMapper searchEventMapper) {
        this.repository = repository;
        this.searchEventMapper = searchEventMapper;
    }

    @EventListener
    @Transactional
    public void on(PlatformCreatedEvent event) {
        SearchPlatform platform = searchEventMapper.toSearchPlatform(event);
        repository.save(platform);
    }

    @EventListener
    @Transactional
    public void on(PlatformUpdatedEvent event) {
        SearchPlatform platform = repository.findById(event.id()).orElseThrow(() ->
                new IllegalStateException("Search platform projection not found : " + event.id()));

        searchEventMapper.updateSearchPlatform(event, platform);

        repository.save(platform);
    }

    @EventListener
    @Transactional
    public void on(PlatformDeletedEvent event) {
        repository.deleteById(event.id());
    }

    @EventListener
    @Transactional
    public void on(ProductUpdatedEvent event) {
        repository.updateProductName(event.id(), event.name());
    }

    @EventListener
    @Transactional
    public void on(ProductDeletedEvent event) {
        repository.deleteByProductId(event.id());
    }
}
