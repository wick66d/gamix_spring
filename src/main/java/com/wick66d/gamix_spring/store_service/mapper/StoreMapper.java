package com.wick66d.gamix_spring.store_service.mapper;

import com.wick66d.gamix_spring.store_service.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface StoreMapper {
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE) //ignores null values - which dont get updated.
    @Mapping(target = "platform", ignore = true)
    @Mapping(target = "region", ignore = true)
    void updateListing(UpdateListingDTO dto, @MappingTarget Listing listing);
    Listing toEntity(CreateListingDTO dto);
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "categoryType", source = "category.categoryType")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "sellerId", source = "seller.id")
    @Mapping(target = "sellerName", source = "seller.username")
    @Mapping(target = "platformId", source = "platform.id")
    @Mapping(target = "platformName", source = "platform.name")
    @Mapping(target = "regionId", source = "region.id")
    @Mapping(target = "regionName", source = "region.name")
    ListingDTO toDto(Listing listing);



}
