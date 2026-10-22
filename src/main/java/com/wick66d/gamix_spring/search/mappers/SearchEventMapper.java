package com.wick66d.gamix_spring.search.mappers;

import com.wick66d.gamix_spring.search.searchCategory.SearchCategory;
import com.wick66d.gamix_spring.search.searchListing.SearchListing;
import com.wick66d.gamix_spring.search.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.store.events.*;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SearchEventMapper {
    SearchListing toSearchListing(ListingPublishedEvent event);

    SearchPlatform toSearchPlatform(PlatformCreatedEvent event);

    SearchRegion toSearchRegion(RegionCreatedEvent event);

    @Mapping(
            target = "categories",
            expression = "java(new java.util.ArrayList<>())"
    )
    SearchProduct toSearchProduct(ProductCreatedEvent event);

    SearchCategory toSearchCategory(CategoryCreatedEvent event);

    SearchCategory toSearchCategory(CategoryUpdatedEvent event);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "productId", ignore = true)
    @Mapping(target = "productName", ignore = true)
    @Mapping(target = "categoryId", ignore = true)
    @Mapping(target = "categoryName", ignore = true)
    @Mapping(target = "sellerId", ignore = true)
    @Mapping(target = "sellerName", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "listingType", ignore = true)
    void updateSearchListing(ListingUpdatedEvent event, @MappingTarget SearchListing listing);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categories", ignore = true)
    void updateSearchProduct(ProductUpdatedEvent event, @MappingTarget SearchProduct searchProduct);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "productId", ignore = true)
    @Mapping(target = "productName", ignore = true)
    void updateSearchPlatform(PlatformUpdatedEvent event, @MappingTarget SearchPlatform platform);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "productId", ignore = true)
    @Mapping(target = "productName", ignore = true)
    void updateSearchRegion(RegionUpdatedEvent event, @MappingTarget SearchRegion region);
}
