package com.wick66d.gamix_spring.store_service.listing;

import com.wick66d.gamix_spring.events.ListingCreatedEvent;
import com.wick66d.gamix_spring.events.ListingUpdatedEvent;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface StoreEventMapper {
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    ListingCreatedEvent toListingCreatedEvent(Listing listing);
    @Mapping(target = "platformId", source = "platform.id")
    @Mapping(target = "platformName", source = "platform.name")
    @Mapping(target = "regionId", source = "region.id")
    @Mapping(target = "regionName", source = "region.name")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    ListingUpdatedEvent toListingUpdatedEvent(Listing listing);
}
