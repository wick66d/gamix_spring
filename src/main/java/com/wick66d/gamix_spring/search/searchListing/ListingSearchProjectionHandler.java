package com.wick66d.gamix_spring.search.searchListing;

import com.wick66d.gamix_spring.search.mappers.SearchEventMapper;
import com.wick66d.gamix_spring.store.events.*;
import jakarta.transaction.Transactional;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class ListingSearchProjectionHandler {
    private final SearchListingRepository repository;
    private final SearchEventMapper eventMapper;

    ListingSearchProjectionHandler(SearchListingRepository repository, SearchEventMapper eventMapper) {
        this.repository = repository;
        this.eventMapper = eventMapper;
    }

    @EventListener
    @Transactional
    public void on(ListingUnpublishedEvent event) {
        repository.deleteById(event.listingId());
    }

    @EventListener
    @Transactional
    public void on(ListingPublishedEvent event) {
        repository.save(eventMapper.toSearchListing(event));
    }

    @EventListener
    @Transactional
    public void on(ListingInventoryChangedEvent event) {
        repository.findById(event.listingId()).ifPresent(projection -> {
            projection.setQuantityInStock(event.quantityInStock());
            projection.setInventoryStatus(event.inventoryStatus());
        });
    }

    @EventListener
    @Transactional
    public void on(ListingUpdatedEvent event) {
        repository.findById(event.id()).ifPresent(projection -> {
            eventMapper.updateSearchListing(event, projection);
            repository.save(projection);
        });
    }

    @EventListener
    @Transactional
    public void on(ProductUpdatedEvent event) {
        repository.updateProductCopy(event.id(), event.name(), event.marketType());
    }

    @EventListener
    @Transactional
    public void on(CategoryUpdatedEvent event) {
        repository.updateCategoryCopy(event.id(), event.name());
    }

    @EventListener
    @Transactional
    public void on(PlatformUpdatedEvent event) {
        repository.updatePlatformName(event.id(), event.name());
    }

    @EventListener
    @Transactional
    public void on(RegionUpdatedEvent event) {
        repository.updateRegionName(event.id(), event.name());
    }
}
