package com.wick66d.gamix_spring.store.mapper;

import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.events.*;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface StoreEventMapper {
    @Mapping(target = "platformId", source = "platform.id")
    @Mapping(target = "platformName", source = "platform.name")
    @Mapping(target = "regionId", source = "region.id")
    @Mapping(target = "regionName", source = "region.name")
    ListingUpdatedEvent toListingUpdatedEvent(Listing listing);


    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "sellerId", source = "seller.id")
    @Mapping(target = "sellerName", source = "seller.username")
    @Mapping(target = "platformId", source = "platform.id")
    @Mapping(target = "platformName", source = "platform.name")
    @Mapping(target = "regionId", source = "region.id")
    @Mapping(target = "regionName", source = "region.name")
    ListingPublishedEvent toListingPublishedEvent(Listing listing);

    ProductCreatedEvent toProductCreatedEvent(Product product);

    ProductUpdatedEvent toProductUpdatedEvent(Product product);

    @Mapping(target = "productId", source = "product.id")
    CategoryCreatedEvent toCategoryCreatedEvent(Category category);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "productId", source = "product.id")
    CategoryUpdatedEvent toCategoryUpdatedEvent(Category category);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    PlatformCreatedEvent toPlatformCreatedEvent(Platform platform);

    PlatformUpdatedEvent toPlatformUpdatedEvent(Platform platform);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    RegionCreatedEvent toRegionCreatedEvent(Region region);

    RegionUpdatedEvent toRegionUpdatedEvent(Region region);
}
