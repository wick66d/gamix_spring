package com.wick66d.gamix_spring.search.mappers;

import com.wick66d.gamix_spring.search.searchListing.SearchListing;
import com.wick66d.gamix_spring.search.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.store.ListingSnapshot;
import com.wick66d.gamix_spring.store.PlatformSnapshot;
import com.wick66d.gamix_spring.store.ProductSnapshot;
import com.wick66d.gamix_spring.store.RegionSnapshot;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SearchSnapshotMapper {
    SearchListing toSearchListing(ListingSnapshot dto);

    SearchPlatform toSearchPlatform(PlatformSnapshot dto);

    SearchRegion toSearchRegion(RegionSnapshot dto);

    SearchProduct toSearchProduct(ProductSnapshot dto);
    
}
