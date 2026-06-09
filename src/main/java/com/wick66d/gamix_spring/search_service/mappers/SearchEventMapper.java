package com.wick66d.gamix_spring.search_service.mappers;

import com.wick66d.gamix_spring.events.ListingCreatedEvent;
import com.wick66d.gamix_spring.events.ListingUpdatedEvent;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListing;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface SearchEventMapper {
    SearchListing toSearchListing(ListingCreatedEvent event);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateSearchListing(ListingUpdatedEvent event, @MappingTarget SearchListing listing);
}
