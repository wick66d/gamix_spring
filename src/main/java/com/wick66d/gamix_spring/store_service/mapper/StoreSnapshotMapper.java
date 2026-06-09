package com.wick66d.gamix_spring.store_service.mapper;

import com.wick66d.gamix_spring.store_service.category.entities.Category;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import com.wick66d.gamix_spring.store_service.platform.Platform;
import com.wick66d.gamix_spring.store_service.product.entities.Product;
import com.wick66d.gamix_spring.store_service.region.Region;
import com.wick66d.gamix_spring.sync_service.snapshotDTOs.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
//    These maps are used only for the sync to search-svc.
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
    ListingSnapshotDTO toListingSnapshot(Listing listing);
    ProductSnapshotDTO toProductSnapshot(Product product);
    CategorySnapshotDTO toCategorySnapshot(Category category);
    @Mapping(target="productId", source= "product.id")
    PlatformSnapshotDTO toPlatformSnapshot(Platform platform);
    @Mapping(target="productId", source= "product.id")
    RegionSnapshotDTO toRegionSnapshot(Region region);
}
