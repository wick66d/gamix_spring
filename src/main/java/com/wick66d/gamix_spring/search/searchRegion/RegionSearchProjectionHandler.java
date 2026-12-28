package com.wick66d.gamix_spring.search.searchRegion;

import com.wick66d.gamix_spring.search.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.store.events.*;
import jakarta.transaction.Transactional;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class RegionSearchProjectionHandler {
    private final SearchRegionRepository repository;
    private final SearchEventMapper searchEventMapper;

    RegionSearchProjectionHandler(SearchRegionRepository repository, SearchEventMapper searchEventMapper) {
        this.repository = repository;
        this.searchEventMapper = searchEventMapper;
    }

    @EventListener
    @Transactional
    public void on(RegionCreatedEvent event) {
        SearchRegion searchRegion = searchEventMapper.toSearchRegion(event);
        repository.save(searchRegion);
    }

    @EventListener
    @Transactional
    public void on(RegionUpdatedEvent event) {
        SearchRegion region = repository.findById(event.id()).orElseThrow(() ->
                new IllegalStateException("Search region projection not found : " + event.id()));

        searchEventMapper.updateSearchRegion(event, region);

        repository.save(region);
    }

    @EventListener
    @Transactional
    public void on(RegionDeletedEvent event) {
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
