package com.wick66d.gamix_spring.search_service.mappers;

import com.wick66d.gamix_spring.events.*;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListing;
import com.wick66d.gamix_spring.search_service.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search_service.searchRegion.SearchRegion;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface SearchEventMapper {
    SearchListing toSearchListing(ListingCreatedEvent event);
    SearchPlatform toSearchPlatform(PlatformCreatedEvent event);
    SearchRegion toSearchRegion(RegionCreatedEvent event);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateSearchListing(ListingUpdatedEvent event, @MappingTarget SearchListing listing);
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateSearchPlatform(PlatformUpdatedEvent event, @MappingTarget SearchPlatform platform);
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateSearchRegion(RegionUpdatedEvent event, @MappingTarget SearchRegion region);
}
