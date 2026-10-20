package com.wick66d.gamix_spring.search.rebuild;

import com.wick66d.gamix_spring.search.mappers.SearchSnapshotMapper;
import com.wick66d.gamix_spring.search.searchListing.SearchListing;
import com.wick66d.gamix_spring.search.searchListing.SearchListingRepository;
import com.wick66d.gamix_spring.search.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search.searchPlatform.SearchPlatformRepository;
import com.wick66d.gamix_spring.search.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search.searchProduct.repository.SearchProductRepository;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegionRepository;
import com.wick66d.gamix_spring.store.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SearchProjectionRebuilder {
    private final SearchListingRepository listingRepository;
    private final SearchPlatformRepository platformRepository;
    private final SearchRegionRepository regionRepository;
    private final SearchProductRepository productRepository;
    private final SearchSnapshotMapper snapshotMapper;
    private final CatalogExport catalogExport;


    @Transactional
    public void rebuildAll() {
        List<ListingSnapshot> listings = catalogExport.activeListings();
        List<PlatformSnapshot> platforms = catalogExport.platforms();
        List<RegionSnapshot> regions = catalogExport.regions();
        List<ProductSnapshot> products = catalogExport.products();
        listingRepository.deleteAllInBatch();
        productRepository.deleteAllInBatch();
        platformRepository.deleteAllInBatch();
        regionRepository.deleteAllInBatch();

        List<SearchListing> searchListings = listings.stream()
                .map(snapshotMapper::toSearchListing)
                .toList();
        List<SearchProduct> searchProducts = products.stream()
                .map(snapshotMapper::toSearchProduct)
                .toList();
        List<SearchPlatform> searchPlatforms = platforms.stream()
                .map(snapshotMapper::toSearchPlatform)
                .toList();
        List<SearchRegion> searchRegions = regions.stream()
                .map(snapshotMapper::toSearchRegion)
                .toList();


        listingRepository.saveAll(searchListings);
        productRepository.saveAll(searchProducts);
        platformRepository.saveAll(searchPlatforms);
        regionRepository.saveAll(searchRegions);
    }
}
