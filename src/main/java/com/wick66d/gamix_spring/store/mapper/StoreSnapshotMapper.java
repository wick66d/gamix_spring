package com.wick66d.gamix_spring.store.mapper;

import com.wick66d.gamix_spring.store.*;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface StoreSnapshotMapper {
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
    ListingSnapshot toListingSnapshot(Listing listing);

    ProductSnapshot toProductSnapshot(Product product);

    CategorySnapshot toCategorySnapshot(Category category);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    PlatformSnapshot toPlatformSnapshot(Platform platform);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    RegionSnapshot toRegionSnapshot(Region region);
}
