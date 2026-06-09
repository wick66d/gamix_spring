package com.wick66d.gamix_spring.search_service.mappers;

import com.wick66d.gamix_spring.search_service.searchProduct.searchCategory.SearchCategory;
import com.wick66d.gamix_spring.search_service.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListing;
import com.wick66d.gamix_spring.search_service.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search_service.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.sync_service.snapshotDTOs.*;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SearchSnapshotMapper {
    SearchListing toSearchListing(ListingSnapshotDTO dto);
    SearchPlatform toSearchPlatform(PlatformSnapshotDTO dto);
    SearchRegion toSearchRegion(RegionSnapshotDTO dto);
    SearchProduct toSearchProduct(ProductSnapshotDTO dto);
    SearchCategory toSearchCategory(CategorySnapshotDTO dto);
}
