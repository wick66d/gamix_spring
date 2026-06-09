package com.wick66d.gamix_spring.sync_service;

import com.wick66d.gamix_spring.search_service.mappers.SearchSnapshotMapper;
import com.wick66d.gamix_spring.search_service.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search_service.searchProduct.repository.SearchProductRepository;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListing;
import com.wick66d.gamix_spring.search_service.searchListing.SearchListingRepository;
import com.wick66d.gamix_spring.search_service.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search_service.searchPlatform.SearchPlatformRepository;
import com.wick66d.gamix_spring.search_service.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.search_service.searchRegion.SearchRegionRepository;
import com.wick66d.gamix_spring.sync_service.snapshotDTOs.ListingSnapshotDTO;
import com.wick66d.gamix_spring.sync_service.snapshotDTOs.PlatformSnapshotDTO;
import com.wick66d.gamix_spring.sync_service.snapshotDTOs.ProductSnapshotDTO;
import com.wick66d.gamix_spring.sync_service.snapshotDTOs.RegionSnapshotDTO;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SearchSyncService {
    private final SearchListingRepository listingRepository;
    private final SearchPlatformRepository platformRepository;
    private final SearchRegionRepository regionRepository;
    private final SearchProductRepository productRepository;
    private final StoreClient storeClient;
    private final SearchSnapshotMapper snapshotMapper;

    @Transactional
    public void syncAll(){
        List<ListingSnapshotDTO> listings = storeClient.getAllListingsForSearch();
        List<PlatformSnapshotDTO> platforms = storeClient.getAllPlatformsForSearch();
        List<RegionSnapshotDTO> regions = storeClient.getAllRegionsForSearch();
        List<ProductSnapshotDTO> products = storeClient.getAllProductsForSearch();
        listingRepository.deleteAll();
        productRepository.deleteAll();
        platformRepository.deleteAll();
        regionRepository.deleteAll();

        List<SearchListing> searchListings = listings.stream()
                .map(snapshotMapper::toSearchListing)
                .toList();
        List<SearchProduct> searchProducts = products.stream()
                .map(snapshotMapper::toSearchProduct)
                .toList();
//        List<SearchPlatform> searchPlatforms = platforms.stream()
//                .map(snapshotMapper::toSearchPlatform)
//                .toList();
        for(var platform : platforms){
            SearchPlatform searchPlatform = snapshotMapper.toSearchPlatform(platform);
            platformRepository.save(searchPlatform);
        }
        List<SearchRegion> searchRegions = regions.stream()
                .map(snapshotMapper::toSearchRegion)
                .toList();


        listingRepository.saveAll(searchListings);
        productRepository.saveAll(searchProducts);
//        platformRepository.saveAll(searchPlatforms);
        regionRepository.saveAll(searchRegions);
    }
}
