package com.wick66d.gamix_spring.store_service.mapper;

import com.wick66d.gamix_spring.store_service.category.dtos.CategoryDTO;
import com.wick66d.gamix_spring.store_service.category.dtos.CreateCategoryDTO;
import com.wick66d.gamix_spring.store_service.category.entities.Category;
import com.wick66d.gamix_spring.store_service.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store_service.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import com.wick66d.gamix_spring.store_service.platform.Platform;
import com.wick66d.gamix_spring.store_service.platform.PlatformDTO;
import com.wick66d.gamix_spring.store_service.platform.UpdatePlatformDTO;
import com.wick66d.gamix_spring.store_service.region.Region;
import com.wick66d.gamix_spring.store_service.region.RegionDTO;
import com.wick66d.gamix_spring.store_service.region.UpdateRegionDTO;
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

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    CategoryDTO toCategoryDTO(Category category);
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    PlatformDTO toPlatformDTO(Platform platform);
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE) //ignores null values - which dont get updated.
    @Mapping(target = "product", ignore = true)
    void updatePlatform(UpdatePlatformDTO dto, @MappingTarget Platform platform);
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    RegionDTO toRegionDTO(Region region);
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE) //ignores null values - which dont get updated.
    @Mapping(target = "product", ignore = true)
    void updateRegion(UpdateRegionDTO dto, @MappingTarget Region region);
}
