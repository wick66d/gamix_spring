package com.wick66d.gamix_spring.search.mappers;

import com.wick66d.gamix_spring.search.searchProduct.searchCategory.SearchCategory;
import com.wick66d.gamix_spring.search.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search.searchListing.SearchListing;
import com.wick66d.gamix_spring.search.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.sync.snapshotDTOs.*;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SearchSnapshotMapper {
    SearchListing toSearchListing(ListingSnapshotDTO dto);
    SearchPlatform toSearchPlatform(PlatformSnapshotDTO dto);
    SearchRegion toSearchRegion(RegionSnapshotDTO dto);
    SearchProduct toSearchProduct(ProductSnapshotDTO dto);
    SearchCategory toSearchCategory(CategorySnapshotDTO dto);
}
