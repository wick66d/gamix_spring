package com.wick66d.gamix_spring.store_service.listing;

import com.wick66d.gamix_spring.store_service.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface StoreMapper {
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE) //ignores null values - which dont get updated.
    void updateListing(UpdateListingDTO dto, @MappingTarget Listing listing);
    Listing toEntity(CreateListingDTO dto);
    ListingDTO toDto(Listing listing);
}
